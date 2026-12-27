# URL shortener: solution

> **Spoilers.** Try the problem first. This is one good answer, not the only one.

## Requirements

**Features:** create a short link, with an optional custom name and expiry; redirect to the original address; show clicks per link per hour.

**Left out:** editing destinations, custom domains, detailed visitor analytics.

**Targets**

- Redirects take under 100 ms at the 99th percentile and are 99.99% available.
- A link works as soon as its creator receives it.
- Click counts may be a few minutes late and slightly off.
- A disabled link stops working quickly.

## Estimates that matter

| Number | Result | What it decides |
| --- | --- | --- |
| 10 billion redirects a month | About 3,900 a second, 39,000 at peak | Reads need a store that spreads load, and a cache at the edge |
| 100 million new links a month | About 39 a second, 390 at peak | Writes are small, so creating codes needs nothing clever |
| Five years of links | 6 billion links; at 500 bytes each, 3 TB | Too big to rely on memory, comfortable for a partitioned store |
| 7 characters from 62 | 3.5 trillion codes | At 6 billion links, 0.17% of codes are taken, so random picks rarely collide |

## Entities and API

A **link** has a code, destination, owner, creation time, expiry and status. A **click count** has a code, an hour and a total.

```
POST /v1/links            {url, custom_name?, expires_at?}  -> 201 {code, short_url}
GET  /v1/links            the caller's links, paginated
GET  /v1/links/{code}/clicks?from=&to=                      -> hourly totals
POST /v1/links/{code}/disable
GET  /{code}                                                -> 302 to the destination, or 404
```

The owner comes from the authentication token. `POST /v1/links` accepts an `Idempotency-Key` header, so a client can retry after a timeout without creating a second link.

## High-level design

```mermaid
flowchart LR
    visitor[Visitor] --> cdn[CloudFront + WAF]
    creator[Link creator] --> cdn
    cdn -->|"/{code}, on a cache miss"| redirect[Redirect service<br/>ECS on Fargate]
    cdn -->|"/v1/*"| links[Link service<br/>ECS on Fargate]
    redirect --> table[(DynamoDB<br/>links)]
    links --> table
    links --> counts[(DynamoDB<br/>hourly clicks)]
    table -->|stream of new links| scan[Lambda<br/>address check]
    scan -->|disable if harmful| table
    cdn -->|real-time logs| stream[Kinesis Data Streams]
    stream --> agg[Lambda<br/>hourly totals]
    agg --> counts
    stream --> firehose[Data Firehose] --> raw[(S3<br/>raw clicks)]
```

**Create.** The link service checks the address, picks a random code and writes it to DynamoDB on the condition that the code doesn't exist. A custom name uses the same write, and a conflict returns `409`.

**Redirect.** CloudFront answers from its cache when it can. Otherwise the redirect service reads one item by its key, checks the status and expiry, and returns a `302`.

**Count.** CloudFront logs every request, including those served from cache. A stream consumer turns the logs into hourly totals, so counting adds nothing to the redirect path.

The redirect and link services are separate so that a bad release or a surge in link creation can't take redirects down.

## Deep dives

### 1. Creating unique codes

| Option | For | Against |
| --- | --- | --- |
| Hash the address and shorten it | Same address gives the same code | Shortened hashes still collide, and one shared code can't have two owners or expiry dates |
| Counter, written in base 62 | Never collides, shortest codes | Needs a coordinated counter, and people can guess every link by counting |
| Random code with a conditional write | No coordination, hard to guess | Needs a retry on the rare collision |

**Choice: random.** At five years of links, about 1 in 600 writes needs a second try, and at a few hundred writes a second that is negligible. The conditional write is what guarantees uniqueness; the randomness only makes conflicts rare. Use a cryptographically secure random source.

**What would change it:** a need for much shorter codes. With 5 characters there are only 916 million codes, fewer than the number of links.

### 2. Fast, available redirects

**301 or 302?** Browsers can keep a `301` indefinitely, so repeat visits would skip us: clicks go uncounted and a disabled link keeps working. Use `302` with separate cache times for browsers and the edge:

```
Cache-Control: max-age=0, s-maxage=30
```

Browsers ask every time. CloudFront may reuse the answer for 30 seconds, or until the link expires if that is sooner.

**Is a second cache needed?** Not at first. A 30-second edge cache absorbs popular links, but most links are opened rarely and will miss. So size the table for the full peak: 39,000 eventually consistent reads a second use about 20,000 read units, because each one costs half a unit for a small item. DynamoDB spreads that across partitions by code. A new on-demand table starts with 12,000 read units a second, so set its warm throughput before launch.

Add ElastiCache or DynamoDB Accelerator only if measurements show that DynamoDB's latency or cost is a problem. Another cache is another thing to fail and another place where a disabled link lives on.

**A new link must work at once.** Eventually consistent reads can miss a link created a moment ago. When the first read finds nothing, the redirect service repeats it as a strongly consistent read before it returns `404`. CloudFront also keeps a `404` for 10 seconds by default, so lower that, or a custom name that someone tried too early will look broken after it is created.

### 3. Counting clicks

| Option | For | Against |
| --- | --- | --- |
| Increment a counter on each redirect | Simple | A write on every read, a hot key for popular links, and cached redirects are missed |
| The redirect service publishes an event | Easy to add details | Cached redirects are missed |
| Read the CDN's logs | Sees every request, adds no latency | Best effort, and arrives slightly late |

**Choice: CDN logs.** CloudFront's real-time logs usually arrive within seconds but aren't guaranteed to be complete, which fits a requirement for approximate counts.

The stream can deliver a record twice. For approximate counts, that is acceptable. **If counts were used for billing**, this design would be wrong: the redirect would need to record each click durably, and the totals would need deduplication by event ID.

## Operations

| If this fails | Visitors see | Response |
| --- | --- | --- |
| One Availability Zone | Nothing | Services run in three zones, and DynamoDB replicates across zones |
| DynamoDB | Popular links keep working for a while; others fail | Send `stale-if-error` so the edge can keep serving links it already holds |
| Click pipeline | Nothing; counts are late | Kinesis keeps the records, and the consumer catches up |
| Address check | Nothing; harmful links live longer | Retry, and alert on the age of the oldest unchecked link |

**Monitoring:** redirect success rate and 99th percentile latency, measured at the edge; DynamoDB throttling; age of the oldest click record. The first pages someone. The last can wait until morning.

**Cost:** traffic drives it, meaning edge requests, logs and stream volume rather than storage. If logs become expensive, sample them and scale the counts up.

**Rollout:** release the redirect service to a small share of traffic first and roll back automatically if errors rise.

**Expiry:** DynamoDB's time to live deletes expired items within a few days, not on time. The redirect service must check `expires_at` itself.

## AWS choices

| Need | Choice | Why | Consider instead when |
| --- | --- | --- | --- |
| Link store | DynamoDB, key = `code` | Lookups by one key, conditional writes, spreads load | Aurora, if links need joins or rich queries |
| A user's links | Secondary index on owner and creation time | Paginated in order | One owner creates more than about 1,000 links a second |
| Edge cache | CloudFront | Close to visitors, absorbs hot links, logs every request | |
| Services | ECS on Fargate | Steady high traffic, no servers to manage | Lambda, for low or uneven traffic |
| Click stream | Kinesis Data Streams | Destination for real-time logs, several consumers | |
| Raw clicks | Data Firehose to S3 | Cheap storage for later analysis | |

## Answer to the twist

**50,000 requests a second for one link.** All reads for one code go to one partition, which serves at most 3,000 read units a second, or 6,000 eventually consistent reads. Without a cache this link would be throttled. The edge cache solves it: each edge location asks the origin about once every 30 seconds, however many visitors it has. CloudFront also combines simultaneous misses for the same object into one request to the origin. Set the cache policy's minimum time to 1 second rather than 0, because `max-age=0` with a minimum of 0 can turn that off. Test it before the broadcast.

**Disable within one minute.** Worst case, the edge holds an answer for 30 seconds after the change, which leaves half the budget. Browsers hold nothing, because `max-age` is 0. Three details matter:

- After a disable, the redirect service must use a strongly consistent read or accept a short extra delay.
- `stale-if-error` weakens the promise during an outage. Cap it at a few minutes and tell the abuse team, or leave it out if the promise must hold even then.
- For urgent cases, also send a CloudFront invalidation for that path.

A strong answer says that the cache time is the dial between the two requirements, and picks a value on purpose.

## Role notes

**Tech lead.** Split ownership between redirects and link management, with the table's schema as the contract. To migrate from MySQL: copy existing links, write new links to both, compare results in the background, move reads over gradually, then stop writing to MySQL. Old codes keep working because they are stored as they are. For a second Region, note that DynamoDB global tables, by default, resolve simultaneous writes by keeping the last one. Two Regions could each accept the same custom name, so either send all creation to one Region or use the multi-Region strong consistency mode.

**Manager.** Launch create, redirect, disable and basic counts. Leave out custom names and self-service reports. A key-generation service solves a problem this scale doesn't have: ask the engineer what failure it prevents, and compare that with the cost of running it.

## Common mistakes

- Building a key-generation service for a few hundred writes a second.
- Choosing `301` without noticing what it does to counting and disabling.
- Adding a cache but not saying how long entries live or what that breaks.
- Relying on time to live to stop expired links on time.

## Further reading

- [DynamoDB: designing partition keys](https://docs.aws.amazon.com/amazondynamodb/latest/developerguide/bp-partition-key-design.html)
- [DynamoDB: warm throughput](https://docs.aws.amazon.com/amazondynamodb/latest/developerguide/warm-throughput-scenarios.html)
- [DynamoDB: time to live](https://docs.aws.amazon.com/amazondynamodb/latest/developerguide/TTL.html)
- [DynamoDB: global tables](https://docs.aws.amazon.com/amazondynamodb/latest/developerguide/V2globaltables_HowItWorks.html)
- [CloudFront: caching and simultaneous requests](https://docs.aws.amazon.com/AmazonCloudFront/latest/DeveloperGuide/RequestAndResponseBehaviorCustomOrigin.html)
- [CloudFront: real-time logs](https://docs.aws.amazon.com/AmazonCloudFront/latest/DeveloperGuide/real-time-logs.html)
- [CloudFront: how error responses are cached](https://docs.aws.amazon.com/AmazonCloudFront/latest/DeveloperGuide/HTTPStatusCodes.html)
