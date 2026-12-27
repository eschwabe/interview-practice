# Estimation

Estimate only when the answer changes a decision. Say the decision first: "I want to know whether one database can take the writes." Then round hard, do the arithmetic aloud, and use the result.

Four decisions are usually worth a calculation:

| Question | Calculate | It decides |
| --- | --- | --- |
| Can one machine or one key take this load? | Requests a second, at peak | Whether to partition, and by what |
| Does it fit in memory? | Items × size | Cache or in-memory store, or disk |
| How much data moves? | Bytes a second | CDN, direct uploads, compression |
| How many workers? | Rate × time per job | Concurrency, connection and account limits |

## Numbers to remember

**Time**

- A day is 86,400 seconds. Call it 100,000.
- A month is about 2.6 million seconds.
- 1 million a day is about 12 a second. 1 billion a day is about 12,000 a second.
- Peaks are often 2 to 10 times the average. Ask, or state the factor you chose.

**Size**

- A thousand is KB, a million MB, a billion GB, a trillion TB, a quadrillion PB. In an interview, ignore the difference between 1,000 and 1,024.
- A small database row: 100 bytes to 1 KB. A compressed photo: 200 KB to 2 MB. A minute of HD video: tens of MB.
- 1 GB a second is 8 gigabits a second. Networks are quoted in bits.

**Latency** (orders of magnitude, not promises)

| Operation | About |
| --- | --- |
| Read from memory | 100 nanoseconds |
| Random read from an SSD | 100 microseconds |
| Round trip between zones in one Region | 1 millisecond |
| Round trip between the US and Europe | 80 to 100 milliseconds |

**Availability**

| Target | Downtime in a 30-day month |
| --- | --- |
| 99.9% | 43 minutes |
| 99.95% | 22 minutes |
| 99.99% | 4.3 minutes |

Dependencies multiply. A request that needs three services at 99.9% each succeeds about 99.7% of the time.

## Worked examples

These are not problems in this repository, so they spoil nothing.

### Driver locations

*200,000 drivers are online, and each sends its position every 4 seconds. Where do we store it?*

- 200,000 ÷ 4 = **50,000 writes a second**.
- The latest position for everyone: 200,000 × 100 bytes = **20 MB**.
- The full history: 50,000 × 100 bytes = 5 MB a second, or about **430 GB a day**.

**Decision:** keep the latest positions in memory, partitioned for write rate rather than size. Send the history through a stream to object storage, and don't put it in the main database.

### Photo viewing

*10 million people a day each view 50 photos of 200 KB. Can our servers send them?*

- 10 million × 50 × 200 KB = **100 TB a day**.
- 100 TB ÷ 86,400 = 1.2 GB a second, or about **9 gigabits a second** on average and 28 at three times that.

**Decision:** serve photos from a CDN, with object storage behind it. The application servers should never touch the bytes.

### Image resizing

*500 uploads a second at peak, and each takes 2 seconds to resize. How many workers?*

- Work in progress = rate × time: 500 × 2 = **1,000 at once**.

**Decision:** put a queue in front so that a spike waits instead of failing. On Lambda, 1,000 is the whole default concurrency for an account in a Region, so raise the limit or cap this function, or it will starve everything else.

## Practice

Work these out, then open the answer.

<details><summary>A game has 5 million daily players who each send 40 score updates. Can one DynamoDB partition key hold a global counter that every update increments?</summary>

5 million × 40 = 200 million a day, or about 2,300 a second on average. One partition takes at most 1,000 write units a second, so no. Split the counter across keys, or add updates up in a stream first.

</details>

<details><summary>A service keeps 90 days of logs from 2,000 servers, each writing 50 KB a second. How much storage?</summary>

2,000 × 50 KB = 100 MB a second, or 8.6 TB a day. Over 90 days that is about 780 TB before compression. Keep recent logs searchable and move older ones to object storage.

</details>

<details><summary>A partner API answers in 300 ms and allows 20 connections. How many calls a second can we make?</summary>

Each connection manages 1 ÷ 0.3 = 3.3 calls a second, so 20 connections give about 67. If you need more, you need batching, caching or a higher limit; adding servers won't help.

</details>

## Common mistakes

- Calculating storage for five years and never mentioning it again.
- Using the average when the design has to survive the peak.
- Sizing for memory when the limit is throughput, or the other way round.
- Precision. "About 40,000 a second" is a better answer than "38,580".
