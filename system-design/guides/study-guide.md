# Study guide

The ideas behind most system design answers, in about ten minutes of reading. Read it once to find your gaps, then again the day before an interview. The other guides have the detail. This one sticks to general ideas and doesn't discuss any problem's solution.

## How to study

Try each question under [Test yourself](#test-yourself) aloud first. Study only what you can't explain in a minute, then practice, because most of what is scored is how you reason under time.

| Time you have | Do this |
| --- | --- |
| One evening | This page, the [framework](framework.md), and one 20-minute drill |
| One week | Also read [estimation](estimation.md), your [role](roles.md) and the [AWS building blocks](aws-building-blocks.md), then do two full mocks |
| Four weeks | One mock, two drills and one redo a week, as in [session types](../README.md#session-types) |

With time for only three problems, do the URL shortener for the basics, the notification system for asynchronous work, and ticket booking for contention. For lead and manager roles, swap the first for the monolith migration.

## The interview in one minute

1. **Requirements (5 min):** three features, what is out of scope, targets with numbers.
2. **Entities and API (7 min):** main objects, endpoints, what a retry does.
3. **High-level design (15 min):** the simplest diagram that satisfies every endpoint.
4. **Deep dives (13 min):** the two hardest parts, with options, a choice and what you give up.
5. **Operations (5 min):** failure, monitoring, cost, rollout.

## Core ideas

### Choosing a database

Start from the queries, not the product.

- **Relational:** joins, transactions across rows, and queries you can't predict. A good default until one writer can't keep up.
- **Key-value or document:** known lookups by key, spread over many machines. You design the keys around the queries, and new kinds of query are costly.
- **Search index:** text matching and ranking. Treat it as a copy that you can rebuild, not as the source of truth.
- **Object storage:** large files. Keep only their metadata in the database.

An **index** makes reads faster and writes slower. In an index on several columns, put the columns you match exactly first, then the one you sort or filter by range.

### Scaling reads

Work down this list, and stop when the target is met:

1. Fix the query or add an index.
2. Cache the result.
3. Add read replicas, which can be slightly behind the writer.
4. Store the answer in the shape it is read, and update it when the data changes.

### Caching

The usual pattern is **cache-aside**: look in the cache, and on a miss read the database and fill the cache. For any cache, be ready to say:

- **How stale can it be?** That sets the expiry time, or tells you to delete the entry on each write.
- **What if a popular entry expires?** Every request reaches the database at once. Let one request refill it, and vary expiry times.
- **What if the cache is down?** The database must survive the extra load, or you must shed some.

### Scaling writes

- **Batch or queue** the writes, if the caller doesn't need the result at once.
- **Partition (shard)** the data. Choose a key that spreads load evenly and keeps data that is read together in one place.
- **Watch for hot keys.** Adding partitions doesn't help when one key takes the traffic. Split that key, or absorb its writes in a buffer.

**Consistent hashing** maps keys to machines so that adding one moves only a small share of the keys. Many databases and caches do this, or something like it, for you.

Partitioning makes joins, transactions and unique values across partitions harder, so do it last.

### Consistency

- **Strong:** a read sees the latest completed write. Use it where a stale answer does harm, such as an account balance.
- **Eventual:** copies catch up later. Fine for counts, profiles and search results.
- **Read your own writes:** people see their own changes at once, though others may wait. Often this is all that users need.

**CAP in one line:** when the network splits a system's copies apart, each copy must either refuse some requests or risk a wrong answer. Decide this for each operation, not for the whole system. When nothing is broken, the trade is between consistency and latency.

### Two people changing the same thing

| Approach | Use it when |
| --- | --- |
| One atomic update with a condition | The rule fits in one statement. Try this first |
| Version number, retry if it changed | Conflicts are rare |
| Lock the row | Conflicts are common and the work is short |
| One queue or worker for each key | Conflicts are constant, or order matters |

A lock held outside the database can expire while its owner is still working, so the database must still reject the late write.

### Asynchronous work

Use a queue when the work is slow, spiky or can fail without failing the request. The price is that the user gets "accepted" instead of "done", so say how they learn the result.

Assume that messages arrive **more than once and out of order**. Give each operation an ID so that repeating it is harmless, which is called **idempotency**.

For a change across several services, prefer a **saga**: a series of local transactions, each with a step that undoes it.

### Talking to clients

| Style | Use it when |
| --- | --- |
| REST | Public or simple APIs. The default |
| gRPC | Internal calls between services that need speed and strict contracts |
| GraphQL | Many kinds of client need different parts of the same data |
| Polling | Updates can wait several seconds |
| Server-sent events | Updates flow only from server to client |
| WebSocket | Both sides send at any time |
| Webhook | You are telling another company's server |

For long lists, page with a **cursor** ("after this item") instead of an offset. Offsets get slower as they grow, and skip or repeat items when the list changes.

### Staying up

- **Remove single points of failure.** Run in several zones, and keep servers stateless so that any one can be replaced.
- **Set timeouts, then retry with backoff and jitter.** Retries without limits turn a slow service into a dead one.
- **Stop calling what is broken.** A circuit breaker fails fast and gives the other side time to recover.
- **Degrade on purpose.** Decide which features to drop first under load.
- **Know your recovery targets.** RPO is how much data you can lose; RTO is how long you can be down.

### Security

Authenticate at the edge, and check permission again where the data is read. Give each service only the access it needs, encrypt data in transit and at rest, and keep secrets and personal data out of logs.

## Useful sentences

- "I'll design for this scale. At ten times that, this part breaks first."
- "I'm choosing A over B because of this requirement. The cost is C."
- "I'd start with one database, and partition it when writes pass this number."
- "The user sees this when that dependency is down."
- "I haven't used that. My assumption is this, and I'd check it by testing that."

## Test yourself

Answer aloud before you open each one.

<details><summary>Reads are slow and the database is at 90% CPU. What do you do first?</summary>

Find the queries that use the most CPU, and look for a missing index or a repeated query. Caches and replicas come after that, because both add stale data and more to run.

</details>

<details><summary>A user changes their name, reloads, and sees the old one. What happened, and how do you fix it?</summary>

The read probably went to a replica or cache that hadn't caught up. Send that user's reads to the writer for a short time after a change, and delete the cache entry on each write.

</details>

<details><summary>You partition fitness workouts by date. What goes wrong?</summary>

All of today's writes go to one partition while the rest sit idle. Partition by user and sort by date within each user, if most reads are for one person's history.

</details>

<details><summary>A client times out while creating an order and tries again. How do you avoid two orders?</summary>

The client sends the same unique ID with both tries. The server stores that ID with the order in one transaction, under a unique constraint, and returns the first result for a repeat.

</details>

<details><summary>Two editors save the same wiki page at the same moment. How do you avoid losing one edit?</summary>

Store a version number and update only if it still matches the one the editor loaded. The second save fails, and that editor is shown the newer text to merge.

</details>

<details><summary>A queue's backlog keeps growing. What do you check?</summary>

Compare the arrival rate with the rate of finished work. If workers are failing, look for a message that is retried forever or a slow dependency. If they are healthy, add workers, unless what they call is the limit.

</details>

<details><summary>When would you not use microservices?</summary>

When one team owns everything, or the boundaries aren't clear yet. Separate services add network failures, versioned contracts and data split across databases. They pay off when teams need to release independently or parts scale very differently.

</details>

## The day before

- Reread the [common mistakes in the framework](framework.md) and the [numbers to remember](estimation.md#numbers-to-remember).
- Prepare two systems you have worked on: the scale, one hard decision, one failure and what you changed.
- Practice drawing in the tool the interview uses.
- Don't start a new problem. Redo one you know, and stop early.
