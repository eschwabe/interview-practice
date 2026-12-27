# Notification system: solution

> **Spoilers.** Try the problem first. This is one good answer, not the only one.

## Requirements

**Features:** send one notification by push, email or SMS; send a campaign to a large audience; respect preferences and quiet hours; report status for 30 days.

**Left out:** writing content, choosing audiences, an in-app inbox.

**Targets**

- Login codes reach the provider within 5 seconds at the 99th percentile, even during a campaign.
- A campaign of 20 million finishes within 30 minutes.
- An accepted urgent message is never lost. Rare duplicates are acceptable.
- One team can't slow down another.

## Estimates that matter

| Number | Result | What it decides |
| --- | --- | --- |
| 200 million a day | About 2,300 a second on average | Modest; queues and workers handle it easily |
| 20 million in 30 minutes | About 11,000 a second | Campaigns set the peak, five times the average, so they need their own path |
| Two status events per message, 300 bytes each | 120 GB a day, 3.6 TB for 30 days | Needs a partitioned store that expires old data |

## Entities and API

A **notification** has an ID, user, template, category, expiry and status per channel. A **campaign** has an audience, template and state. **Preferences** belong to a user.

```
POST /v1/notifications   {user_id, template, data, category, dedupe_key, expires_at?}  -> 202 {id}
GET  /v1/notifications/{id}
POST /v1/campaigns       {audience, template, start_at}                                -> 202 {id}
POST /v1/campaigns/{id}/cancel
PUT  /v1/users/{id}/preferences
```

The reply is `202 Accepted`, sent once the message is safely in a queue. The `dedupe_key` comes from the caller, such as `order-812-shipped`, so a retried request doesn't notify twice.

## High-level design

```mermaid
flowchart LR
    teams[Internal teams] --> api[Notification API<br/>ECS]
    api -->|urgent| uq[[SQS<br/>urgent]]
    api -->|campaign| camp[Campaign expander<br/>ECS]
    aud[(S3<br/>audience file)] --> camp
    camp -->|paced| bq[[SQS<br/>bulk]]
    uq --> ur[Router<br/>urgent pool]
    bq --> br[Router<br/>bulk pool]
    prefs[(DynamoDB<br/>preferences)] --> ur
    prefs --> br
    ur --> ucq[[SQS, urgent<br/>one per channel]]
    br --> bcq[[SQS, bulk<br/>one per channel]]
    ucq --> us[Senders<br/>urgent pool]
    bcq --> bs[Senders<br/>bulk pool]
    us --> prov[SES, End User Messaging,<br/>push services]
    bs --> prov
    prov -->|delivered, bounced,<br/>opened| ev[Status events] --> status[(DynamoDB<br/>status, 30 days)]
    us --> status
    bs --> status
```

1. The API checks the request and puts it on a queue. It returns only after SQS accepts the message, so an accepted message is stored durably.
2. A **router** loads preferences, picks channels, fills in the template and puts one message on each channel's queue. If quiet hours apply, it schedules the message for later instead.
3. A **sender** calls the provider and records the result.
4. Providers report delivery, bounces and opens later. Those update the same status record.

Urgent and bulk messages never share a queue or a worker.

## Deep dives

### 1. Keeping login codes fast

SQS has no priorities. In one shared queue, a login code would wait behind millions of promotions.

| Option | For | Against |
| --- | --- | --- |
| One queue, more workers | Simple | Workers scale after the backlog forms, and providers limit how fast you can drain it |
| Separate queues, shared workers | Fewer services | Bulk work can still occupy every worker |
| Separate queues and workers | Bulk can't touch urgent | Some idle capacity |

**Choice: separate queues and workers.** Also reserve part of each provider's sending limit for urgent messages, because that limit is shared even when the queues aren't.

**Between teams,** use [SQS fair queues](https://docs.aws.amazon.com/AWSSimpleQueueService/latest/SQSDeveloperGuide/sqs-fair-queues.html): set the message group ID to the team, and SQS favors other teams while one has a large backlog. This doesn't cap a team's rate, so set a quota per team in the API as well.

### 2. Duplicates

Standard queues can deliver a message twice, and workers crash. So before sending, the sender claims the message with a conditional write: *set status to `sending` if it is `queued`*. A second delivery fails the condition and stops.

One gap remains:

1. The sender calls the provider, and the provider accepts.
2. The sender crashes before recording it.
3. The record says `sending`. Did it go out?

If the provider accepts an idempotency key, retry with the same key. Otherwise nobody can know, and the choice depends on the message:

| Kind | When stuck in `sending` | Why |
| --- | --- | --- |
| Login code | Send again | Two codes are a small annoyance; none is a locked-out user |
| Marketing | Don't send again | One missed promotion is harmless; duplicates annoy people |

This is why **exactly-once delivery isn't something to promise**. Say what you do instead: at least once for urgent messages, at most once for marketing.

### 3. When providers misbehave

- **Slow or limiting us:** cap the calls in progress per provider, and pace sends to its limit. Work waits in the queue, not in memory.
- **Temporary errors:** retry with backoff and jitter by making the message invisible for longer each time.
- **Permanent errors:** don't retry. Mark a bad address so that nobody sends to it again. [SES counts hard bounces and complaints against your account](https://docs.aws.amazon.com/ses/latest/dg/send-email-concepts-deliverability.html) and can cut your quota or close it.
- **Repeated failure:** after a few attempts, move the message to a dead-letter queue, with an alarm and a way to replay it.
- **Too late to matter:** check `expires_at` just before sending. A ten-minute-old login code should be dropped, not delivered.

### 4. Campaigns

Expanding 20 million users in one process would lose its place on a crash. Split the audience file into 20,000 chunks of 1,000 users and queue one job per chunk. Each user's dedupe key is the campaign ID plus the user ID, so repeating a chunk is safe. Release chunks at about 11 a second, which gives 11,000 messages a second and finishes on time.

For quiet hours, send by time zone where possible. A single deferred message can use a one-time schedule in EventBridge Scheduler, which also [delivers at least once](https://docs.aws.amazon.com/scheduler/latest/UserGuide/what-is-scheduler.html), so the same claim protects it.

## Operations

**Monitoring:** time from acceptance to provider for urgent messages; age of the oldest message in each queue; success rate by provider and country; dead-letter count. Page on the first two for urgent only. A bulk backlog can wait until morning.

**Security:** login codes and phone numbers pass through here. Encrypt the queues, keep message contents out of logs, and let each team send only its own categories.

**Cost:** SMS usually dominates, by far. Prefer push where the user has it, and set a spending alarm per team.

**Rollout:** start with one team and one channel. Move email over by category and compare delivery rates with the old path.

## AWS choices

| Need | Choice | Why | Consider instead when |
| --- | --- | --- | --- |
| Work queues | SQS standard | Durable, scales, fair queues | FIFO, if one user's messages must stay in order |
| Workers | ECS on Fargate | Steady load, controlled concurrency | Lambda, at lower volume |
| Status and dedupe | DynamoDB, expiring after 30 days | Conditional writes, expiry | |
| Email and SMS | SES and End User Messaging | Managed delivery and feedback | A second provider, for backup or coverage |
| Push | SNS mobile push | One interface to Apple and Google | Calling them directly, if you need every feature |
| Reports | Status events to S3, with Athena | Cheap for occasional questions | |

## Answer to the twist

**Stop the campaign.** Set its state to `cancelled`. The expander stops releasing chunks, and senders check the state just before each send, using a copy no more than 10 seconds old. Messages already queued are dropped when they reach a sender. Don't purge the queue: other teams' messages are in it too.

Four million people have the wrong link. Fix the link's destination if you control it, which is faster than any second message. A correction must be a new campaign, or the dedupe keys would block it.

Checking just before sending is the general rule. It handles cancellations, expiry and changed preferences in one place.

**SMS failure in one country.** The success rate for that country drops, which is why it is measured by country. Then:

1. Send that country's SMS through a second provider. This needs a contract and test traffic in advance; it can't be set up during an outage.
2. On the sign-in page, offer another way to get a code, such as email or an authenticator app.
3. Let queued codes expire. When the provider recovers, nobody wants a burst of old codes.

Login comes first: it blocks people now, and the campaign needs only one switch.

## Role notes

**Tech lead.** Give teams control of templates and categories, and keep channels, limits and preferences central. Send marketing email from a separate domain and address pool, so that a bad campaign can't stop login emails arriving. Move the most painful team first, not the largest.

**Manager.** Start with urgent email and push: every team needs them, and the risk is low. Then add campaigns, then SMS. Promise a delivery time for urgent messages only, publish it, and settle the argument between marketing and security with it: security gets the speed, marketing gets the volume.

## Common mistakes

- One queue for everything.
- Claiming exactly-once delivery.
- Retrying a login code for an hour.
- Checking preferences when a campaign starts, not when each message is sent.

## Further reading

- [Amazon: timeouts, retries and backoff with jitter](https://builder.aws.com/content/3EumjoZascWd1oZiEgL8ORlv3qE/timeouts-retries-and-backoff-with-jitter)
- [SQS: fair queues](https://docs.aws.amazon.com/AWSSimpleQueueService/latest/SQSDeveloperGuide/sqs-fair-queues.html)
- [SES: deliverability and reputation](https://docs.aws.amazon.com/ses/latest/dg/send-email-concepts-deliverability.html)
