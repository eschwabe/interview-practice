# Rate limiter: interviewer notes

> **Spoilers.** Don't read this if you plan to practice the problem.

**What it tests:** sharing a counter between many servers without making it a bottleneck, and deciding what happens when the limiter itself fails.

## Answers to clarifying questions

Give these only when asked.

| If asked about | Answer |
| --- | --- |
| Who is limited | Customer accounts, identified by API key. There are 20,000 |
| Traffic | 50,000 requests a second at peak, over about 100 API servers |
| Limits | Set by plan. Most customers get 100 requests a second; the largest gets 5,000 |
| Bursts | Allow short bursts of up to twice the limit |
| Different endpoints | A few expensive endpoints have a second, lower limit |
| Accuracy | Within about 5% is fine |
| Added latency | Under 5 ms at the 99th percentile |
| If the limiter fails | The API must stay up |
| Changing a limit | Takes effect within a minute, without a release |
| Over the limit | Reject the request; don't queue it |
| Traffic with no valid key | Block it cheaply, before it reaches the API servers |
| Regions | One Region, three zones |

## Hints

Start with the first and stop as soon as the candidate moves.

| Stuck on | Hints |
| --- | --- |
| Where to count | "What happens if each server counts by itself?" Then: "What could all the servers share?" |
| Algorithm | "What happens at the edge of your time window?" Then: "How would you allow a short burst?" |
| Two servers at once | "Two servers read the same count at the same moment. What then?" |
| Failure | "The counter store takes two seconds to answer. What does the customer see?" |

## Deep dives

If the candidate doesn't choose, ask about these in order.

1. Which algorithm, and how is it kept correct with 100 servers?
2. What happens when the counter store is slow or down?
3. Why build this instead of using what API Gateway or WAF provides?

## Twist

Give this at about 25 minutes.

> We just signed a customer who will send 60,000 requests a second. Separately, finance wants to bill customers by the number of requests they make each month, and suggests using the limiter's counters.

The first part creates a hot key. The second is a trap: a limiter may be approximate and may lose data, and a bill may not.

## Follow-ups by role

**Senior engineer**

- Write the check as pseudocode. What runs in the store and what runs on the server?
- What do you return to a rejected client, and how should it behave?
- How would you test that the limit holds with 100 servers?

**Tech lead or staff engineer**

- Ten teams run their own services. Is this a library, a sidecar or a service? What makes you change your mind?
- How do you turn limits on for customers who have never had one?
- We are adding a second Region. Is a customer's limit global or per Region?

**Engineering manager**

- A large customer complains that you rejected valid traffic during a sale. What do you want to know, and what do you change?
- Would you build this or buy it? What would decide it?
- Who sets the limits: engineering, product or sales?

## What separates the scores

- **2:** Picks an algorithm by name, uses a shared store, but reads and writes the count in separate steps, or has no answer for a failed store.
- **3:** Updates the count in one atomic step, compares two algorithms, sets a short timeout and lets traffic through when the store fails.
- **4:** Keeps some protection while the store is down, sees the hot key coming, and separates limiting from billing without being led there.
