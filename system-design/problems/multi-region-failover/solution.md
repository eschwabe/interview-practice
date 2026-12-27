# Multi-region failover: solution

> **Spoilers.** Try the problem first. This is one good answer, not the only one.

## Requirements

"Never again" needs numbers, and not everything needs the same ones:

| Function | Back within | May lose |
| --- | --- | --- |
| Taking orders and payments | 15 minutes | A few seconds, which can be identified |
| Carts | 15 minutes | About a second |
| Browsing the catalog | 15 minutes | Nothing, since it rarely changes |
| Reports, catalog editing | 24 hours | Up to a day |

**Constraint:** up to 40% more than today's cost, and a team of 15.

**Left out:** failures of a single zone, which the current design already survives.

## Estimates that matter

| Number | Result | What it decides |
| --- | --- | --- |
| Copying typically under 1 second behind, 200 writes a second | Up to about 200 writes at risk | Meets the target, if those writes can be found |
| 15 minutes | Detect 3, decide 4, switch 5, check 3 | Nothing may need building or restoring during a failover |
| 40% more cost | About 40% of a full copy | A smaller standby, not a second full site |

## High-level design

```mermaid
flowchart TB
    users[Stores and customers] --> dns[Route 53<br/>switched by routing controls]
    dns --> main
    dns -.->|after failover| standby
    subgraph main[Main Region: all traffic]
        a1[ECS<br/>full size] --> au1[(Aurora<br/>writer)]
        a1 --> dy1[(DynamoDB<br/>carts)]
        a1 --> q1[[SQS]]
        s1[(S3 images)]
    end
    subgraph standby[Second Region: running, smaller]
        a2[ECS<br/>core services] --> au2[(Aurora<br/>read-only copy)]
        a2 --> dy2[(DynamoDB<br/>carts)]
        a2 --> q2[[SQS]]
        s2[(S3 images)]
    end
    au1 -->|about 1 s behind| au2
    dy1 <-->|global table| dy2
    s1 --> s2
    watch[Checks from outside<br/>the main Region] -.->|test orders| dns
```

The second Region always runs a small, working copy of the core services. Failing over means promoting its database, adding capacity and moving traffic.

## Deep dives

### 1. Which strategy?

The [four standard strategies](https://docs.aws.amazon.com/whitepapers/latest/disaster-recovery-workloads-on-aws/disaster-recovery-options-in-the-cloud.html), with rough figures for a system of this size:

| Strategy | Recovery time | Extra cost | Verdict |
| --- | --- | --- | --- |
| Backup and restore | Hours | Very low | Right for reports, too slow for orders |
| Pilot light: data copied, servers off | Tens of minutes | Low | Everything must start at the worst moment |
| **Warm standby: small, running copy** | Minutes | Medium | **Meets the target and the budget** |
| Active in both Regions | Near zero | High, in money and complexity | More than was asked for |

**Choice: warm standby for orders, backup and restore for the rest.** Mixing them is what keeps the cost under 40%.

A running standby has another advantage: you know that it works, because it answers test traffic all day. Servers that are only started in a disaster are servers that nobody has tested.

**Capacity.** During a large outage, many customers ask for servers in the same few Regions. Don't count on getting them. Reserve enough capacity in advance for the core services at peak, use some of it for the standby, and let test environments borrow the rest.

### 2. Data

| Data | How it is copied | Note |
| --- | --- | --- |
| Orders | [Aurora Global Database](https://docs.aws.amazon.com/AmazonRDS/latest/AuroraUserGuide/aurora-global-database.html) | Typically under a second behind. One Region writes |
| Carts | [DynamoDB global table](https://docs.aws.amazon.com/amazondynamodb/latest/developerguide/bp-global-table-design.html) | If both Regions change one cart, the last write wins |
| Images | S3 replication | Also turn on versioning |
| Container images, secrets, encryption keys | Copied on every release | The easiest to forget. Without them nothing starts |
| Queued messages | **Not copied** | See below |

**Queues.** Messages in the failed Region are stuck there. So don't let the queue be the only record of work. Each order row has a processing state, and after a failover a job finds orders that weren't finished and queues them again. Processing must be safe to repeat, because the old messages will still be there when the Region returns.

**Copies aren't backups.** A bug that deletes orders deletes them in both Regions within a second. Keep point-in-time backups too, with a copy in the second Region.

### 3. The failover

**Who decides?** A person decides, and everything after that is automatic. A wrong failover loses data and causes its own outage, so a single alarm shouldn't start one. Give the on-call engineer clear rules and the authority to act without waking an executive:

> Fail over if orders have been failing by more than half for 5 minutes, checks from outside the Region agree, and nothing was released in the last 30 minutes.

**The steps**

| Minute | Step |
| --- | --- |
| 0 to 3 | Checks from outside the Region detect the problem and page someone |
| 3 to 7 | The on-call engineer checks the rules and decides |
| 7 | Stop writes in the main Region, if it can still be reached |
| 7 to 11 | Promote the second Region's database. Add capacity at the same time |
| 11 to 12 | Move traffic |
| 12 to 15 | Place test orders, watch real ones, tell the stores |

**One writer only.** The worst outcome isn't downtime. It is both Regions accepting orders, which leaves two histories to merge by hand. Before promoting, block writes in the old Region: change its database access or put the application into read-only mode. If the Region can't be reached, make sure that it comes back read-only. Applications start in read-only mode and check which Region is active before accepting writes.

**Don't depend on what is broken.** AWS services have a part that does the work and a part that changes settings, and the first is more dependable. [AWS advises](https://docs.aws.amazon.com/whitepapers/latest/disaster-recovery-workloads-on-aws/disaster-recovery-options-in-the-cloud.html) using only the first in a failover. So use Route 53 health checks that act as switches, rather than editing DNS records during an outage. [ARC Region switch](https://aws.amazon.com/blogs/aws/introducing-amazon-application-recovery-controller-region-switch-a-multi-region-application-recovery-service/) can run the whole plan from the healthy Region. Check your own tools as well: can people still sign in, release code and read the runbook with the main Region down?

**Finding lost orders.** Each store's app keeps the orders it sent for a day. After the failover, apps send recent ones again, and duplicates are ignored by order ID. Compare with the payment provider's records too, since a payment without an order is a lost order.

**Going back** is a planned move, days later, once the old Region has caught up. Aurora's switchover loses no data when both sides are healthy. Do it on a quiet morning.

## Operations

**Practice** is what makes this real.

1. Read through the plan together.
2. Fail over a test environment.
3. Fail over production on a quiet morning, with a planned switchover.
4. Then do it every quarter, and run from the second Region for a week. That proves it can carry the load.

**Keep the Regions the same.** One pipeline releases to both, the second first. A daily check compares versions, settings and service limits. Limits are set by Region, and a forgotten one can stop a failover.

**Monitoring:** how far behind the copy is, with an alert at 5 seconds; test orders in both Regions; time since the last successful practice.

**Cost:** the standby's servers, the second database, and data sent between Regions. Compare it with one outage: hours of lost orders across 4,000 stores.

## AWS choices

| Need | Choice | Why | Consider instead when |
| --- | --- | --- | --- |
| Orders | Aurora Global Database | Copies quickly, planned and unplanned promotion | Aurora DSQL, if both Regions must write |
| Moving traffic | Route 53 with ARC routing controls | Works without settings changes | Global Accelerator, if clients hold on to old DNS answers |
| Running the plan | ARC Region switch | Ordered steps, run from the healthy Region | Scripts, for a very small system |
| Capacity | On-Demand Capacity Reservations with ECS on EC2 | Guaranteed servers | Fargate, if you accept the risk of a shortage |

## Answer to the twist

**2 a.m., and 90 seconds behind.** Failing over now would lose about 90 × 200 = 18,000 writes, far more than "a few seconds". Meanwhile, 80% of requests still work.

A half-broken Region is harder than a dead one, because both choices cost something. In order:

1. **Look for a local fix.** Is it one zone? If so, move traffic away from that zone. Was something just released? Undo it.
2. **Turn a loss into a wait.** If the Region doesn't recover, stop accepting orders there. With no new writes, the copy can catch up. If it does, promote with little or nothing lost. A few minutes of downtime costs less than 18,000 lost writes.
3. **Set a limit.** If the copy hasn't caught up after about 5 minutes, or the Region gets worse, fail over anyway, record the exact point, and recover the rest from the stores' apps and the payment provider.

The rules should cover this case in advance. Add one: if the copy is more than 10 seconds behind, stop writes before promoting. At 2 a.m., nobody should be inventing this.

**"Why not run in both all the time?"** It is a fair question, with an honest answer:

- Someone must decide what happens when both Regions change the same thing. For stock and payments, "the last write wins" isn't acceptable.
- Waiting for both Regions on every write avoids that and makes each order slower. DynamoDB's strongly consistent global tables work this way, across three Regions, and [don't support transactions](https://docs.aws.amazon.com/amazondynamodb/latest/developerguide/bp-global-table-design.html).
- It costs about twice today's bill, and every feature becomes harder to build.

There is a middle way: give each store a home Region. Both Regions are in use, each order has one writer, and a failover affects half the stores. Offer that as a second phase if 15 minutes proves too long. First show that a warm standby works in practice.

## Role notes

**Tech lead.** List what the failover needs, including DNS, sign-in, secrets, pipelines, paging and chat, and remove anything that lives only in the main Region. Make "works in both Regions" part of every release, or the second will drift within weeks.

**Manager.** Present it as insurance: the yearly cost beside the cost of last year's outage. Let the on-call engineer decide, and say publicly that a reasonable wrong call won't be held against them, or they will wait too long. If the team calls a test too risky, then the real thing is riskier. Start small, and in daylight.

## Common mistakes

- Choosing an architecture before agreeing on recovery targets.
- Forgetting queues, secrets, keys and service limits.
- Letting both Regions accept writes.
- Never testing, or testing only in a test environment.

## Further reading

- [AWS: disaster recovery options](https://docs.aws.amazon.com/whitepapers/latest/disaster-recovery-workloads-on-aws/disaster-recovery-options-in-the-cloud.html)
- [AWS: rely on the data plane during recovery](https://docs.aws.amazon.com/wellarchitected/latest/framework/rel11-bp04.html)
- [Aurora Global Database](https://docs.aws.amazon.com/AmazonRDS/latest/AuroraUserGuide/aurora-global-database.html)
- [DynamoDB: global table design](https://docs.aws.amazon.com/amazondynamodb/latest/developerguide/bp-global-table-design.html)
