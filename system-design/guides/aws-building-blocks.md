# AWS building blocks

For each need: a sensible default, when to choose something else, and the limit most likely to come up. Name the need first and the product second.

Limits were checked against AWS documentation in December 2026. Many are defaults that AWS will raise, and they change, so confirm any that a design depends on.

## Choosing a service

### Running code

| Need | Default | Choose something else when |
| --- | --- | --- |
| A steady service | ECS on Fargate | EKS, if the company already runs Kubernetes. EC2, for special hardware or very large steady load |
| Short, uneven or event-driven work | Lambda | ECS, if load is high and constant, or jobs run past Lambda's time limit |
| A workflow with several steps | Step Functions | Code in one service, if the steps are few and quick |

### Storing data

| Need | Default | Choose something else when |
| --- | --- | --- |
| Lookups by a known key, at any scale | DynamoDB | You need joins, or don't know the queries yet |
| Relations, transactions, flexible queries | Aurora PostgreSQL | One writer can't keep up, or you need to write in several Regions: consider Aurora DSQL or DynamoDB global tables |
| Files and large objects | S3 | Programs need a shared file system: EFS |
| Very fast shared state, or a cache | ElastiCache with Valkey | Data can't be lost: use a database, or a cluster with durability turned on |
| Text or vector search | OpenSearch Service | PostgreSQL's own search or vector support is enough |
| Analysis of large history | S3 with Athena | Many people run frequent, complex queries: Redshift |

### Moving data

| Need | Default | Choose something else when |
| --- | --- | --- |
| Hand work to a pool of workers | SQS standard queue | Order matters within a group: SQS FIFO |
| Tell several systems the same thing | SNS, with an SQS queue per subscriber | You need to route on content, or connect other AWS services: EventBridge |
| Ordered, replayable events with several readers | Kinesis Data Streams | The team knows Kafka or needs its tools: Amazon MSK |
| Do something at a set time | EventBridge Scheduler | A delay of up to 15 minutes: an SQS message timer |

**Queue or stream?** A message in a queue belongs to one worker and is deleted when done. A record in a stream stays, so several readers can each go through it, more than once. If you want to add a second reader next year, that points to a stream, or to SNS in front of queues.

### Entry points

| Need | Default | Choose something else when |
| --- | --- | --- |
| Cache and protect at the edge | CloudFront with WAF | |
| Spread HTTP traffic over containers | Application Load Balancer | You need raw TCP or UDP: Network Load Balancer |
| API keys, per-client plans, Lambda behind HTTP | API Gateway | Traffic is high and steady, and you don't use those features |
| Push messages to connected clients | API Gateway WebSocket | You need long connections or custom protocols: your own servers on ECS |

## Limits worth knowing

| Service | Limit | Why it matters |
| --- | --- | --- |
| [DynamoDB partition](https://docs.aws.amazon.com/amazondynamodb/latest/developerguide/bp-partition-key-design.html) | 3,000 read units and 1,000 write units a second | One hot key can't go faster, whatever the table's capacity |
| [DynamoDB item](https://docs.aws.amazon.com/amazondynamodb/latest/developerguide/Constraints.html) | 400 KB; a transaction covers 100 items and 4 MB | Large lists need splitting or S3 |
| [SQS message](https://docs.aws.amazon.com/AWSSimpleQueueService/latest/SQSDeveloperGuide/quotas-messages.html) | 1 MiB, kept up to 14 days, hidden up to 12 hours, delayed up to 15 minutes | Put big payloads in S3 and send a pointer |
| [Kinesis shard](https://docs.aws.amazon.com/streams/latest/dev/key-concepts.html) | Writes: 1 MB or 1,000 records a second. Reads: 2 MB a second | Also the limit for one partition key |
| [Lambda](https://docs.aws.amazon.com/lambda/latest/dg/gettingstarted-limits.html) | 30 minutes, 10 GB of memory, 6 MB payload, 1,000 at once by default | The concurrency is shared by the whole account in a Region |
| [API Gateway](https://docs.aws.amazon.com/apigateway/latest/developerguide/limits.html) | 10,000 requests a second by default, in most Regions | Shared by all APIs in the account and Region |
| [API Gateway WebSocket](https://docs.aws.amazon.com/apigateway/latest/developerguide/apigateway-execution-service-websocket-limits-table.html) | 2-hour connections, 10 minutes idle, 500 new connections a second by default | Clients must reconnect, and reconnects use up the 500 |
| [S3 requests](https://docs.aws.amazon.com/AmazonS3/latest/userguide/optimizing-performance.html) | At least 3,500 writes or 11,000 reads a second for each partitioned prefix | Scales up gradually, so spread keys before a surge |
| [S3 multipart upload](https://docs.aws.amazon.com/AmazonS3/latest/userguide/qfacts.html) | 10,000 parts of 5 MiB to 5 GiB; objects up to 48.8 TiB | Part size limits file size |
| [ElastiCache Serverless](https://docs.aws.amazon.com/AmazonElastiCache/latest/dg/Scaling-serverless.html) | 30,000 processing units a second for each hash slot | The hot key limit for a cache |
| [Aurora](https://docs.aws.amazon.com/AmazonRDS/latest/AuroraUserGuide/CHAP_Limits.html) | One writer, 15 readers, 128 or 256 TiB by version | Readers don't help with writes |

Older study material often has lower numbers. Lambda's limit was 15 minutes for years, for example, and an SQS message was 256 KB.

## Patterns to reach for

- **Make retries safe.** Queues, streams and schedulers can deliver more than once. Give each operation an ID, and record it with a conditional write before acting.
- **Set a timeout on every remote call.** Retry with backoff and jitter, at one layer only. Amazon's article on [timeouts, retries and backoff](https://builder.aws.com/content/3EumjoZascWd1oZiEgL8ORlv3qE/timeouts-retries-and-backoff-with-jitter) is worth reading in full.
- **Give failures somewhere to go.** Every queue needs a dead-letter queue, an alarm on it, and a way to replay it.
- **Don't write to two systems in one request.** One can fail. Write to the database, then publish from its change stream.
- **Separate what must stay up from what can wait.** Use different queues, workers and limits for each.
- **Keep large files off your servers.** Give clients a short-lived presigned URL and let them talk to S3.

## Final check

Before you finish a design, run through the six pillars of the [Well-Architected Framework](https://docs.aws.amazon.com/wellarchitected/latest/framework/definitions.html), one question each:

1. **Operational excellence:** how do we ship a change and undo it?
2. **Security:** who can reach the data, and how would we know if someone did?
3. **Reliability:** what happens when a zone or a dependency fails?
4. **Performance efficiency:** what is the bottleneck, and when do we hit it?
5. **Cost optimization:** what is the largest line on the bill?
6. **Sustainability:** what runs or is stored when nobody needs it?

## Services to avoid in a new design

Older guides still suggest these. Each is gone or closed to new customers.

| Service | Status | Use instead |
| --- | --- | --- |
| App Runner | Closed to new customers, April 2026 | ECS on Fargate, or Lambda |
| App Mesh | Ended September 2026 | ECS Service Connect or VPC Lattice |
| QLDB | Ended July 2025 | Aurora PostgreSQL with an append-only table |
| Timestream for LiveAnalytics | Closed to new customers, June 2025 | Managed Service for Prometheus for metrics, or Timestream for InfluxDB |
| Kinesis Data Analytics for SQL | Ended January 2026 | Managed Service for Apache Flink |
| Pinpoint campaigns | Ended October 2026 | SES and AWS End User Messaging |
| Kendra | Closed to new customers, July 2026 | OpenSearch Service |
| Bedrock Agents Classic | Closed to new customers, July 2026 | Check the current Bedrock documentation |

Sources: [AWS service availability update, June 2026](https://aws.amazon.com/about-aws/whats-new/2026/06/aws-service-availability/) and [a history of retired AWS services](https://hidekazu-konishi.com/entry/aws_retired_services_history_and_timeline.html). The replacements are suggestions.
