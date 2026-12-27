# Monolith migration to AWS: solution

> **Spoilers.** Try the problem first. This is one good answer, not the only one.

## Requirements

**Must have:** leave the data center within 18 months, without losing orders or harming the busy season.

**Should have:** faster, safer releases for search and checkout.

**Left out:** splitting up everything, and changing the database engine before the move.

The two goals pull against each other. One has a date and the other doesn't, so the date sets the order: **move first, then improve.**

**Targets**

- No planned interruption over 30 minutes.
- Every step can be undone.
- No risky change in November or December.

## Estimates that matter

| Number | Result | What it decides |
| --- | --- | --- |
| 8 TB over 1 Gbps | About 18 hours at full speed, 36 at half | The network is enough. No need to ship disks |
| 100 queries a page × 10 ms | 1 extra second a page | The application and database must move together |
| 18 months from January | One busy season, and an end date in June of next year | The switch is best before November, or in January to March |
| 60 engineers | The move can't take everyone | Two teams move; six keep the business going |

The second row shapes the plan. "Move the servers first and the database later" sounds safe, and would make every page a second slower for months.

## The target

**Today**

```mermaid
flowchart LR
    users[Customers] --> mono[Monolith<br/>40 servers] --> db[(Oracle<br/>8 TB)]
    readers[Warehouse, finance] --> db
```

**After the move**

```mermaid
flowchart LR
    users[Customers] --> edge[CloudFront +<br/>load balancer] --> mono[Same monolith<br/>in containers on ECS] --> db[(RDS for Oracle)]
    db --> replica[(Read replica)]
    readers[Warehouse, finance] --> replica
```

**After improving**

```mermaid
flowchart LR
    users[Customers] --> route[Routing layer]
    route --> search[Search service<br/>OpenSearch]
    route --> mono[Smaller monolith]
    route --> checkout[Checkout service<br/>own database]
    mono -->|product events| search
    mono <-->|order and stock events| checkout
```

## The plan

| When | What | Finished when |
| --- | --- | --- |
| January to March | AWS accounts, network, private link, security, monitoring, automated releases. Find everything that touches the database | A test version of the monolith runs in AWS |
| April to June | Containers. Copy the database and keep it in step. Full-size load tests | The AWS copy handles peak traffic in a test |
| July to September | Three rehearsals. Fix what they show. Move the nightly readers | Two rehearsals in a row have no surprises |
| Early October | **Switch over.** If not ready, wait until January | All traffic runs in AWS |
| November and December | Nothing risky. Watch and tune | The busy season went well |
| January to June | Close the data center. Take out search, then checkout | Contract ends |

The plan keeps a second window from January to March. A plan with only one chance isn't a plan.

## Deep dives

### 1. Move, adapt or rewrite?

| Option | For | Against |
| --- | --- | --- |
| Move as it is | Fastest, least change | Old problems come along |
| Move with small changes: containers, managed database | Better releases and backups, code nearly unchanged | Some work |
| Split into services during the move | Ends in the right place | Two hard projects at once, with a fixed date |

**Choice: the second.** When something breaks after the switch, there must be few possible causes. If the code, the engine and the location all changed, nobody will know where to look.

Keep Oracle for now, on RDS. Converting 400 stored procedures to PostgreSQL is a project of its own. Check early that RDS for Oracle supports every feature in use, and what the license costs there. If a feature is missing, run Oracle on EC2.

### 2. Moving the database

**Before**

1. [AWS Database Migration Service](https://docs.aws.amazon.com/dms/latest/userguide/CHAP_Task.CDC.html) copies all 8 TB, then keeps copying changes from Oracle's logs. AWS promises no maximum delay, so measure it at peak.
2. Validate continuously. DMS can [compare rows](https://docs.aws.amazon.com/dms/latest/userguide/CHAP_Validating.html), but only in tables with a primary key, and it adds load to both sides. Add your own checks: orders by day, revenue by day, stock by product.
3. Copy what the tool may not, such as sequences, triggers and scheduled jobs. A sequence that restarts too low would issue order numbers twice.

**The night of the switch**

| Minute | Step |
| --- | --- |
| 0 | Show a maintenance page. Stop writes and scheduled jobs |
| 5 | Wait for the last changes to arrive |
| 10 | Compare counts and totals. Set sequences |
| 15 | Start copying in the *other* direction, from AWS back to the data center |
| 18 | Staff place real orders in the new system |
| 25 | **Decide: continue or go back** |
| 28 | Open to customers |

**Going back.** Before opening, it is easy: remove the maintenance page. Afterwards, new orders exist only in AWS, which is why changes are copied back. Returning then loses nothing. Keep this for two weeks, and agree beforehand what would trigger it. After that, fix problems where you are.

Shorten the DNS lifetime in the days before, or put CloudFront in front early, so that switching the origin is instant.

### 3. Taking out the first service

Use the [strangler fig pattern](https://docs.aws.amazon.com/prescriptive-guidance/latest/cloud-design-patterns/strangler-fig.html): a routing layer sends some paths to a new service and the rest to the monolith, and more moves over time.

**Search first.** The business wants it, it only reads, and a failure is easy to undo. The monolith records product changes in an outbox table, in the same transaction as the change itself. A publisher sends them to the search service. Compare results silently, then move traffic from 1% to 100%.

**Checkout second.** It writes orders and money, so it needs the experience from search. Give it its own database, with one rule: **each table has one owner.** Others receive events or call its API. Two systems writing to one table is how orders go missing.

**How many services?** Probably five or six, along the lines of the business: catalog and search, checkout, orders, customers, stock. With 8 teams, 40 services would mean that nobody understands the whole. A smaller monolith that works well is a fine place to stop.

## Operations

**Risks to look for early**

- **Hidden users of the database.** Two are known, and there are always more. Watch the connections for a month, including the end of a quarter.
- **Fixed addresses** and passwords in old code and partners' firewalls.
- **Jobs** that assume a local disk or one server.

**Monitoring:** measure response times, errors and orders a minute in the old system now. Without that, nobody can say whether the new one is worse.

**Cost:** expect to pay for both sites for about six months. Start with sizes measured in the load tests, and buy commitments only after the busy season.

## AWS choices

| Need | Choice | Why | Consider instead when |
| --- | --- | --- | --- |
| Monolith | ECS on Fargate | Containers without managing servers | EC2, if it can't run in a container |
| Database | RDS for Oracle, in two zones | Same engine, managed backups and failover | Oracle on EC2, for unsupported features |
| Copying data | DMS | Continuous copying, in both directions | Oracle's own tools, if licensed and known |
| Private link | Direct Connect | Steady speed | VPN as a backup, or while waiting for the link |
| Events | EventBridge or SNS with SQS | Several receivers, no servers | Kinesis, if receivers need to replay |

## Answer to the twist

**0.1% of orders don't match.** Don't switch until it is explained. For a shop with a million orders, that is 1,000 customers. The cause matters more than the number:

| Pattern | Likely cause |
| --- | --- |
| Only recent orders | The copy is a little behind. Compare with a time cut-off |
| Certain columns | Differences in dates, decimals, character sets or large fields |
| Certain tables | No primary key, so changes weren't applied correctly |
| Rows changed in AWS | A scheduled job or trigger also ran on the copy |

The last is common: triggers run twice, once in the old system and again when their results are copied. Turn off triggers and jobs in the copy until the switch. Then copy the affected tables again and rehearse once more. The bar is zero unexplained differences.

**Four months less.** The end moves from June to about February. That removes most of the second window.

- **Cut:** taking out search and checkout. They were never needed to leave the building.
- **Keep:** rehearsals, validation and the way back. These are the last things to cut.
- **Protect the October date** by adding people from feature teams now, while it still helps. Pause feature work that touches the database.
- **Have a fallback:** if October fails, the only window left is January. Start negotiating a short extension today, since its price is insurance against missing it.

Tell the executives now, in those words: the date can be met by moving the improvements to later, and not by skipping the checks.

## Role notes

**Tech lead.** Before any workload arrives, AWS needs accounts, network, access rules, logging, backups and one automated way to release. A rewrite in a new language can happen after the move, with its own reasons. Draw service lines where teams and data already separate, and check which tables each part really writes.

**Manager.** Keep six teams on features, with a rule that database changes go through the migration team. Bring in a few people who have done this before, and pair them with your own engineers, who will run it afterwards. Report by proof, not by percentage: "the test copy handled peak traffic" is progress, and "80% complete" isn't.

## Common mistakes

- Splitting the monolith while moving it.
- Leaving the database behind.
- Having no way back once customers are using the new system.
- Scheduling the switch next to the busiest weeks of the year.

## Further reading

- [AWS: strangler fig pattern](https://docs.aws.amazon.com/prescriptive-guidance/latest/cloud-design-patterns/strangler-fig.html)
- [AWS DMS: ongoing replication](https://docs.aws.amazon.com/dms/latest/userguide/CHAP_Task.CDC.html)
- [AWS DMS: data validation](https://docs.aws.amazon.com/dms/latest/userguide/CHAP_Validating.html)
