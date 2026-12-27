# Multi-region failover: interviewer notes

> **Spoilers.** Don't read this if you plan to practice the problem.

**What it tests:** turning "never again" into recovery targets with a price, and planning the failover itself as carefully as the architecture.

Two terms may come up. The **recovery time** is how long the service may be down. The **recovery point** is how much recent data may be lost.

## Answers to clarifying questions

Give these only when asked.

| If asked about | Answer |
| --- | --- |
| Who uses it | 4,000 stores and their customers, all in the US |
| Traffic | 2,000 requests a second at peak, with 200 database writes a second |
| Recovery time | Taking orders again within 15 minutes |
| Recovery point | Losing a few seconds of orders is acceptable, if we can find out which |
| Less important parts | Reports and catalog editing can be down for a day |
| Today's system | Containers on ECS, Aurora PostgreSQL (2 TB), DynamoDB for carts, S3 for images, SQS for order processing |
| Within the Region | Already runs in three zones |
| Budget | Up to 40% more than today's infrastructure cost |
| Automatic or manual | Open. Say what you recommend |
| Payments | An outside provider, reachable from anywhere |
| Team | 15 engineers, with an on-call rotation |
| Practice | They have never tested recovery |

## Hints

Start with the first and stop as soon as the candidate moves.

| Stuck on | Hints |
| --- | --- |
| Targets | "What does 'doesn't happen again' mean in minutes? In orders?" |
| Data | "The Region fails. Where was the last order written?" |
| Switching | "Who decides, and what do they press?" Then: "Does that button depend on the Region that is down?" |
| Capacity | "Everyone else in that Region is moving at the same moment. Will you get servers?" |

## Deep dives

If the candidate doesn't choose, ask about these in order.

1. Which recovery strategy, and why not a cheaper or a stronger one?
2. What happens to the data, including work in progress?
3. What are the exact steps of a failover, and how long does each take?

## Twist

Give this at about 25 minutes.

> It is 2 a.m. The main Region isn't down, but 20% of requests fail. Copying to the second Region has fallen 90 seconds behind. Do you fail over? The next morning, the CEO asks why you don't simply run in both Regions all the time.

## Follow-ups by role

**Senior engineer**

- What stops the old Region from accepting orders after you have switched?
- What happens to messages in the queues of the failed Region?
- How do you find the orders that were lost?

**Tech lead or staff engineer**

- Which services does the failover itself depend on?
- How do you keep the two Regions the same as teams release every day?
- How do you go back?

**Engineering manager**

- What does this cost, and how do you explain it to the finance team?
- Who may start a failover at night? What if they are wrong?
- The team says that a real test is too risky. What do you say?

## What separates the scores

- **2:** Copies data to another Region and changes DNS, with no targets, no steps and no test.
- **3:** Sets targets by function, picks a strategy to match, times each step and practices.
- **4:** Prevents both Regions from accepting writes, avoids depending on the failed Region, and treats a half-broken Region as harder than a dead one.
