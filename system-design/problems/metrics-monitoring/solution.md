# Metrics monitoring and alerting: solution

> **Spoilers.** Try the problem first. This is one good answer, not the only one.

## Requirements

**Features:** collect metrics; show dashboards; evaluate alert rules; notify the right person.

**Left out:** logs, traces, automatic repair.

**Targets**

- Alerts fire within a minute, even during a major outage.
- Recent dashboards load in under 2 seconds.
- Full detail for 15 days, reduced detail for two years.
- One team can't degrade another's monitoring.

Alerting comes first. If the system has to choose, it drops dashboards before alerts.

## Estimates that matter

A **series** is one metric with one set of labels, such as `cpu{host="web-7"}`.

| Number | Result | What it decides |
| --- | --- | --- |
| 20,000 sources × 500 metrics | 10 million series | The main measure of size and cost |
| Every 15 seconds | About 670,000 samples a second, all day | Writes dominate, and they never pause |
| 58 billion samples a day × 16 bytes | 920 GB a day raw | Too much to store as it is |
| At about 2 bytes compressed | 115 GB a day, 1.7 TB for 15 days | Practical, with a format made for this data |

## Data and API

```
write:  metric name, labels, [(time, value), ...]     batched and compressed
query:  sum by (service) (rate(http_requests_total{status="500"}[5m]))
rule:   query, threshold, how long, severity, team
```

## High-level design

```mermaid
flowchart LR
    hosts[Hosts and containers<br/>with a local agent] -->|batches| gate[Ingest gateway<br/>limits by team]
    gate --> stream[Kinesis<br/>Data Streams]
    stream --> writer[Writers]
    writer --> hot[(Time-series store<br/>15 days, full detail)]
    hot --> roll[Rollup job]
    roll --> cold[(S3<br/>rollups, 2 years)]
    dash[Dashboards] --> query[Query service<br/>with cache]
    query --> hot
    query --> cold
    rules[Alert evaluator<br/>its own capacity] --> hot
    rules --> route[Alert router<br/>group, silence]
    route --> pager[Paging service]
    outside[Heartbeat check,<br/>outside this system] -.-> pager
    rules -.->|always-firing alert| outside
```

1. An agent on each host collects locally, batches, and keeps a few minutes of data if the network fails.
2. The gateway checks the team's limits and drops labels that aren't allowed.
3. The stream absorbs bursts and lets writers catch up after a failure.
4. Rules are evaluated every 30 seconds. The router groups what fires and pages someone.

## Deep dives

### 1. Storing time series

Consecutive samples of one series are nearly the same: times are 15 seconds apart, and values change little. So store each series together, in blocks, and save only the differences. That is how 16 bytes becomes about 2.

| Option | For | Against |
| --- | --- | --- |
| Relational table, one row per sample | Familiar | 58 billion rows a day, and an index that costs more than the data |
| Key-value store, one item per series and hour | Scales | You build compression, queries and rollups yourself |
| Time-series database | Made for this pattern | Suffers when the number of series explodes |

**Choice: a time-series store.** New samples collect in memory, with a log on disk for recovery. Every couple of hours they become a compressed block that never changes. An index maps each label value to its series, which is how `status="500"` finds the right ones quickly.

Spread series over servers by a hash of name and labels, and keep copies in three zones.

**Rollups.** A screen is about 2,000 pixels wide, and a year at 15 seconds is 2 million points. Keep one-minute summaries for 90 days and hourly ones for two years. Each stores the minimum, maximum, sum and count. An average alone would hide spikes, and averages of averages are wrong.

**Percentiles can't be averaged.** The 99th percentile across 200 servers isn't the mean of 200 percentiles. Send histograms, meaning counts by latency range, then add them up and calculate from the total.

**Build or buy?** [Amazon Managed Service for Prometheus](https://docs.aws.amazon.com/prometheus/latest/userguide/AMP_quotas.html) allows 50 million active series and 1.67 million samples a second in a workspace by default. This system needs 10 million and 670,000, so it fits with room to spare. **Choose the managed service** and spend the effort on limits, rules and naming. Running your own makes sense at a much larger size, or when cost demands it.

### 2. Alerts that work in an outage

**No data is a signal.** A server that has crashed reports no errors. Every important rule needs a partner that fires when its data stops.

**Late data.** Evaluate slightly behind the present, about 30 seconds, and require a condition to hold for a few minutes. That avoids alarms caused by samples that haven't arrived.

**Who watches the watcher?** One rule always fires, and sends a heartbeat to a service outside this system, preferably another provider. When the heartbeat stops, that service pages someone.

**Share as little as possible.** The alert path gets its own compute and its own query capacity, so a heavy dashboard can't delay it. Each Region's evaluator also watches the other Region from outside.

**Alert on what users feel.** "5% of checkouts fail" deserves a page. "CPU is at 90%" belongs on a dashboard. For a service with a 99.9% target, [Google's workbook](https://sre.google/workbook/alerting-on-slos/) suggests paging when errors use up the monthly allowance 14.4 times too fast, measured over both the last hour and the last 5 minutes. The long window avoids noise, and the short one ends the alert soon after recovery.

### 3. Limits

Cost follows the number of series, and labels multiply. Five regions × 20 endpoints × 10 status codes is 1,000 series. Add a label with 100,000 customer IDs and it is 100 million.

- Give each team a budget for series, and each metric a limit.
- At the limit, reject *new* series and keep accepting existing ones, so that current alerts keep working.
- Show each team its usage, and warn at 80%.
- Block known bad labels, such as user IDs and full web addresses, at the gateway. Those details belong in logs.

## Operations

| If this fails | What happens | Response |
| --- | --- | --- |
| Gateway | Agents hold a few minutes of data | They resend at random intervals |
| Writers | The stream holds the data | Alerts on data age fire; writers catch up |
| Store | No new alerts from metrics | The heartbeat stops, and the outside service pages someone |

**Monitoring itself:** time from sample to query; rules evaluated on time; series by team.

**Rollout:** run beside the old system and compare which alerts fire. Move one team at a time.

**Cost:** series and samples. Most stored metrics are never looked at, so report the unused ones and drop them.

## AWS choices

| Need | Choice | Why | Consider instead when |
| --- | --- | --- | --- |
| Store, rules and routing | Managed Service for Prometheus | Fits the size, uses a standard query language | Your own cluster, at much larger scale |
| Buffer | Kinesis Data Streams, partitioned by series | Replay after a failure, keeps each series in order | Nothing: agents can write directly at smaller scale |
| Long-term data | S3 | Cheap; read rarely | |
| Dashboards | Managed Grafana | Works with Prometheus | CloudWatch, for AWS metrics alone |

Older guides suggest Timestream for LiveAnalytics. It has been closed to new customers since June 2025.

## Answer to the twist

**200 million series.** The gateway should have stopped this: the metric passes its limit, new series are rejected, and the team is told which label caused it. If that limit doesn't exist yet:

1. Drop the `customer_id` label at the gateway for that metric. This works in seconds and doesn't wait for the team to release a fix.
2. Protect the alert evaluator first. Pause large dashboards if needed.
3. Afterwards, add limits per metric and check labels when code is reviewed.

200 million is also four times the managed service's default quota, so without a limit it would begin rejecting samples from *every* team.

**900 pages.** One cause should produce one page.

- **Group** alerts by service and time, and send one message with a count.
- **Suppress** alerts that depend on something already failing. If the shared database is down, services that use it don't page separately.
- **Route** each service's alert to its own team, and the shared failure to the database team.
- **Review:** count pages for each incident, and delete rules that never lead to action.

## Role notes

**Tech lead.** Publish a short naming standard and a library that follows it, so that the easy way is the right way. Anyone may create an alert that posts to a channel. One that wakes people needs an owner, a runbook and a second reviewer.

**Manager.** At 15% of the bill, find the ten largest teams and the metrics nobody reads before renegotiating anything. Judge alerts by the share that led to action, and by incidents that users reported first. After the unnoticed outage, ask what users saw and why nothing measured that.

## Common mistakes

- Choosing a time-series database without explaining why it fits.
- Averaging percentiles.
- Putting user IDs in labels.
- Running the alerting on the platform it is meant to watch.

## Further reading

- [Google SRE Workbook: alerting on SLOs](https://sre.google/workbook/alerting-on-slos/)
- [Managed Service for Prometheus: quotas](https://docs.aws.amazon.com/prometheus/latest/userguide/AMP_quotas.html)
