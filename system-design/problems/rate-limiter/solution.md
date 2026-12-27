# Rate limiter: solution

> **Spoilers.** Try the problem first. This is one good answer, not the only one.

## Requirements

**Features:** limit requests per customer, with a lower limit on some endpoints; allow short bursts; change limits without a release.

**Left out:** queueing excess requests, billing, protection from large network attacks (AWS Shield and WAF cover that).

**Targets**

- Adds under 5 ms at the 99th percentile.
- Limits hold within about 5%.
- A limiter failure never takes the API down.
- A changed limit applies within a minute.

## Estimates that matter

| Number | Result | What it decides |
| --- | --- | --- |
| Checks | 50,000 a second at peak | Too many for a disk-based store at this latency, fine for a small in-memory cluster |
| State | 20,000 customers × a few limits × 100 bytes = under 10 MB | Memory is irrelevant. Partition for throughput |
| Largest customer | 5,000 checks a second on one key | Well within what one key can take, for now |

## API

The limiter is a check that runs inside each API server:

```
check(customer, endpoint) -> allowed, or rejected with seconds to wait
```

A rejected client gets:

```
HTTP/1.1 429 Too Many Requests
Retry-After: 1
```

The body names the limit that was hit, so the customer can tell a plan limit from an endpoint limit.

## High-level design

```mermaid
flowchart LR
    client[Client] --> edge[CloudFront + WAF<br/>coarse limits by IP]
    edge --> lb[Load balancer]
    lb --> api[API servers on ECS<br/>with limiter library]
    api -->|one atomic script<br/>per request| store[(ElastiCache for Valkey<br/>token buckets)]
    api -->|refresh every 30 s| config[(DynamoDB<br/>plans and limits)]
    api --> backend[Rest of the API]
    api -.->|allowed, rejected,<br/>errors| metrics[CloudWatch]
```

1. WAF drops floods from single addresses before they cost anything.
2. The API server identifies the customer from the key and looks up the limits it holds in memory.
3. The library runs one script in Valkey that refills the customer's bucket, takes a token if there is one, and returns the result.
4. The server continues, or returns `429`.

## Deep dives

### 1. Algorithm

| Option | For | Against |
| --- | --- | --- |
| Fixed window: a count per second | One number, very simple | Allows twice the limit across a boundary: all of one window's requests at its end, then all of the next's at its start |
| Sliding log: store each request's time | Exact | Stores every request; heavy at 5,000 a second |
| Sliding window counter: weight the previous window | Small and close to exact | Bursts are harder to express |
| Token bucket: refill at a steady rate, up to a maximum | Two numbers per key, and burst size is a setting | Slightly harder to explain to customers |

**Choice: token bucket.** The requirement for bursts of up to twice the limit is simply the bucket's size.

**Keeping it correct.** If a server reads the count, decides and then writes, two servers can both spend the last token. Do it in one step in the store:

```
bucket  = read(key), or a full bucket if missing
now     = the store's clock
tokens  = min(burst, bucket.tokens + (now - bucket.time) * rate)
allowed = tokens >= 1
if allowed: tokens = tokens - 1
write(key, tokens, now), expiring once the bucket would be full again
return allowed, and the time until the next token
```

Valkey runs a script to completion before the next command, so nothing can come between. Using the store's clock avoids disagreement between 100 server clocks.

When an endpoint has its own limit, check both buckets in the same script and take tokens only if both have one. Both keys must live in the same hash slot, so put the customer ID in a hash tag: `{cust_42}:all` and `{cust_42}:export`.

### 2. When the store is slow or down

| Option | Result |
| --- | --- |
| Reject everything (fail closed) | A limiter problem becomes a full outage. Right for login attempts, wrong here |
| Allow everything (fail open) | The API stays up, but unprotected, perhaps at the worst moment |
| Allow, with a rough local limit | The API stays up with some protection |

**Choice: fail open, with a local limit.** [Stripe also advises failing open](https://stripe.com/blog/rate-limiters).

- Give the call a short timeout, such as 10 ms. Normal calls take about 1 ms, so a slow store is treated as a failed one.
- After repeated failures, stop calling the store for a few seconds, then try again with a few requests.
- Meanwhile, each server applies its own bucket, set to several times the customer's fair share. Dividing a 100-a-second limit by 100 servers would give 1 each, and uneven traffic would trip it, so be generous.

If a node fails and its replica takes over, [the last few writes can be lost](https://docs.aws.amazon.com/AmazonElastiCache/latest/dg/AutoFailover.html). A few customers get a slightly fuller bucket for a second, which is harmless.

### 3. Build it, or use what AWS has?

| Option | Fits | Doesn't fit |
| --- | --- | --- |
| [API Gateway usage plans](https://docs.aws.amazon.com/apigateway/latest/developerguide/api-gateway-request-throttling.html) | Token bucket per API key, nothing to run | AWS calls the limits best effort. All traffic must go through API Gateway, whose default is 10,000 requests a second for the account |
| [WAF rate rules](https://docs.aws.amazon.com/waf/latest/developerguide/waf-rule-statement-type-rate-based-high-level-settings.html) | Blocking floods at the edge | Counts over one minute at least, and approximately. It can't enforce 100 a second |
| Our own library and Valkey | Exact rules, low latency, control over failure | We run and monitor it |

**Choice: our own, with WAF in front.** If the API already ran on API Gateway at a tenth of this traffic, usage plans would be the better answer. Say so: it shows that you aren't building for its own sake.

## Operations

**Monitoring:** share of requests rejected, by customer; time added by the check; share of checks that fell back to local limits. Page someone when fallback stays on for more than a few minutes. A sudden jump in rejections across many customers usually means a bad limit was published.

**Rollout:** run in a mode that records what it would have rejected without rejecting it. Talk to the customers it would have hit, adjust, then enforce by plan. Keep a switch that turns enforcement off at once.

**Cost:** small. The cluster is a few nodes. Rejecting a request costs far less than serving it.

## AWS choices

| Need | Choice | Why | Consider instead when |
| --- | --- | --- | --- |
| Shared counters | ElastiCache for Valkey, three shards with replicas | Atomic scripts, about 1 ms | DynamoDB, if traffic is low and you'd rather not run a cache |
| Limits by plan | DynamoDB, cached in each server | Durable, rarely changes | AppConfig, if limits are few and engineers set them |
| Edge protection | WAF on CloudFront | Stops traffic before you pay for it | |

## Answer to the twist

**60,000 requests a second for one customer.** Every check for that customer hits one key, and partitioning doesn't help, because one key lives in one place. [ElastiCache Serverless allows 30,000 processing units a second per hash slot](https://docs.aws.amazon.com/AmazonElastiCache/latest/dg/Scaling-serverless.html), and a single node's main thread has a limit of its own.

Hand out tokens in batches. A server takes 600 at a time and spends them locally, so 60,000 checks become about 100 calls a second. The cost is accuracy: some servers hold unused tokens while others run out. Make a batch expire after a second so that leftovers don't add up, and use batches only for customers above a threshold.

**Billing.** Don't use the limiter's counters. They expire, can be lost in a failover, and are skipped when the store is down, all by design. Bills need a durable record: write one usage event per request, or per small batch from each server, to a stream, remove duplicates by event ID, and add them up. The limiter protects the system now; billing explains the past.

## Role notes

**Tech lead.** A library is fastest and has no extra hop, but ten teams means ten upgrades, perhaps in several languages. A sidecar costs a little latency and lets one team release changes. Start with the library while there are one or two languages. For a second Region, give each Region its own limit: a global count would add a cross-Region round trip to every request.

**Manager.** Limits are a product decision with an engineering ceiling. Product and sales choose the plans, and engineering says what the system can carry. Before launch, agree who can raise a customer's limit at night and how. For the angry customer, find out whether they passed their plan's limit or hit a bug, then look at whether the warning they got was clear.

## Common mistakes

- Reading the count and writing it back in two steps.
- Choosing an algorithm by name without saying how it handles a burst.
- Forgetting that a slow limiter does more harm than a dead one.
- Reusing approximate counters for something that must be exact.

## Further reading

- [Stripe: scaling your API with rate limiters](https://stripe.com/blog/rate-limiters)
- [API Gateway: request throttling](https://docs.aws.amazon.com/apigateway/latest/developerguide/api-gateway-request-throttling.html)
- [WAF: rate-based rules](https://docs.aws.amazon.com/waf/latest/developerguide/waf-rule-statement-type-rate-based-high-level-settings.html)
