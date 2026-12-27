# Ticket booking: solution

> **Spoilers.** Try the problem first. This is one good answer, not the only one.

## Requirements

**Features:** show an event's seats; hold up to six for 10 minutes; pay and receive tickets.

**Left out:** search, resale, refunds on request.

**Targets**

- A seat is never sold twice. This matters more than availability.
- The site stays up when two million people arrive in a minute.
- An abandoned seat returns to sale within about 10 minutes.
- Nobody pays without getting a seat or an automatic refund.

## Estimates that matter

| Number | Result | What it decides |
| --- | --- | --- |
| 500,000 tickets a day | About 6 a second | One database is plenty on a normal day |
| 2 million people in a minute | About 33,000 a second arriving, each making several requests | They can't all reach the application |
| 60,000 seats at 2.5 an order | 24,000 orders. Over 20 minutes, 20 a second | Even the largest sale needs few writes. The problem is contention, not volume |

The gap between the last two rows is the whole problem: 2 million people want what 24,000 can have.

## Entities and API

A **seat** belongs to an event and is free, held or sold. A **hold** has seats, an owner and an end time. An **order** has a hold, a payment and a state.

```
GET  /v1/events/{id}/seats                         -> seat map, a few seconds old
POST /v1/events/{id}/holds    {seat_ids}           -> 201 {hold_id, expires_at} or 409
POST /v1/orders               {hold_id, payment}   -> 202 {order_id}
GET  /v1/orders/{id}                               -> pending, confirmed or refunded
```

## High-level design

```mermaid
flowchart LR
    fan[Buyer] --> cdn[CloudFront + WAF]
    cdn -->|not admitted yet| room[Waiting room<br/>static page]
    cdn -->|seat map, cached 2 s| booking
    cdn -->|admitted, with<br/>signed pass| booking[Booking service<br/>ECS]
    booking --> db[(Aurora PostgreSQL<br/>seats, holds, orders)]
    booking --> q[[SQS<br/>payments]]
    q --> pay[Payment worker]
    pay <--> prov[Payment provider]
    pay --> db
    db --> tick[Ticket email]
```

1. For a large sale, buyers first see the waiting room. A signed pass lets them in when their turn comes.
2. The booking service holds seats with one database transaction.
3. The order goes to a payment worker, and the page checks until it is confirmed.
4. The worker marks the seats sold and sends the tickets.

## Deep dives

### 1. Holding seats

| Option | For | Against |
| --- | --- | --- |
| Lock the rows while the person pays | The database does everything | Locks and connections stay open for 10 minutes |
| A lock with an expiry in an in-memory store | Very fast | Two sources of truth. A failover can lose a lock, and then two people hold one seat |
| Mark the row as held, with an end time | One source of truth, short transactions | Must handle expired holds |

**Choice: mark the row.** In one short transaction:

```sql
SELECT seat_id FROM seats
WHERE event_id = $1 AND seat_id = ANY($2)
  AND (status = 'free' OR (status = 'held' AND held_until < now()))
ORDER BY seat_id
FOR UPDATE;

-- If fewer rows came back than were asked for, roll back and return 409.

UPDATE seats
SET status = 'held', hold_id = $3, held_until = now() + interval '10 minutes'
WHERE event_id = $1 AND seat_id = ANY($2);
```

- It takes all the seats or none.
- Rows lock in the same order for everyone, so two overlapping requests wait instead of deadlocking.
- An expired hold counts as free, so no cleanup job has to run on time. A slow job tidies up for the map's sake only.

At 20 orders a second, Aurora handles this easily. **DynamoDB would also work,** with a transaction that updates each seat under a condition. Aurora fits better here because orders, payments and reports need relations.

### 2. Payment

The order moves through states, and each change is a conditional update:

```
held -> paying -> sold
          |
          +-> payment failed -> free
```

- **The buyer clicks twice.** The order ID is also the payment provider's idempotency key, so the card is charged once.
- **We never hear back.** Don't guess. Ask the provider about that order ID until it answers.
- **The hold ends while payment is in progress.** Moving to `paying` stops the hold from expiring, up to a limit such as 15 minutes.
- **Payment succeeds after that limit.** Try to take the seats again. If they are gone, refund automatically and tell the buyer. This should be rare enough that every case is looked at.

### 3. The waiting room

Most of the crowd should never reach our servers. The room is a static page on CloudFront.

**A simple queue has its own bottleneck.** Giving each arrival the next number means 33,000 updates a second to one counter. It also rewards the fastest connection.

**Draw lots instead.** Everyone who arrives before the sale opens gets a signed pass with a random position. Those who arrive later go behind them, by time. Nothing is counted, so there is no hot key.

A small file says which positions may enter now. CloudFront caches it for a few seconds, and each page checks it. A controller moves the number forward to keep about 10,000 people shopping, and slows down if the booking service struggles.

CloudFront checks the pass before forwarding a request, and the booking service checks it again. Passes are tied to an account, so one can't be shared.

[SeatGeek describes another design](https://aws.amazon.com/blogs/architecture/build-a-virtual-waiting-room-with-amazon-dynamodb-and-aws-lambda-at-seatgeek/), using DynamoDB and access tokens.

### 4. The seat map

A map of 60,000 seats is about 60 KB. Rebuild it every two seconds and let CloudFront serve it. It will sometimes show a seat that has just gone. The hold request is what decides, and the page explains a `409` kindly.

## Operations

**Monitoring:** holds and orders a second; share of holds that lead to payment; payment time; age of the oldest order in `paying`; and a constant check that no seat has two sold orders, which must always be zero.

**Before a large sale:** test with a full-size crowd, add capacity in advance instead of relying on autoscaling, stop unrelated releases, and agree who can slow or pause admission.

**If the database fails over,** holds stop for up to a minute or so. Pause admission and show a message. Don't fall back to anything that could sell a seat twice.

**Cost:** small apart from the big sales, when edge traffic dominates.

## AWS choices

| Need | Choice | Why | Consider instead when |
| --- | --- | --- | --- |
| Seats and orders | Aurora PostgreSQL | Transactions over several seats, relations | DynamoDB transactions, for many huge sales at once |
| Waiting room | CloudFront, with S3 and a CloudFront function | Takes the crowd without servers | A specialist vendor, if sales are rare |
| Payments | SQS and ECS workers | Retries, and shields us from a slow provider | Step Functions, if the flow gains more steps |
| Bots | WAF Bot Control | Blocks the simple ones at the edge | |

## Answer to the twist

**The slow provider.** Orders pile up in `paying`, and seats stay locked up.

1. Slow admission straight away, so that people already inside can finish.
2. Keep those seats out of the pool. A slow answer isn't a failure, and releasing them risks selling seats that are being paid for.
3. Tell buyers that their seats are safe and that confirmation will come by email. This stops them trying again.
4. Send *new* orders to a second provider if there is one. Never resend an order in progress, or the buyer could pay twice.

**The bots.** They exploit free holds, so make holds cost something:

- require a verified account and a payment method before holding;
- allow one active hold for each account and each payment method;
- shorten the hold for this event from 10 minutes to 5, for new holds;
- release returned seats in batches at random moments, so that a script can't grab each one at once.

Then cancel holds that match the bot pattern. A wrong guess costs a real fan their seats, so start with the clearest cases.

## Role notes

**Tech lead.** Use one booking path for all events and turn the waiting room on by event. A separate system for big sales would be tested only on the day it matters. Partners should get their own limited set of seats, not direct access to holds.

**Manager.** With six weeks left: load tests, rehearsals, a clear plan for pausing the sale, and support staff ready. Don't change the database or the payment provider. The waiting room looks bad only next to a site that works. The comparison to show marketing is a site that is down.

## Common mistakes

- Holding a database lock while a person types a card number.
- Keeping holds only in a cache.
- Releasing a seat because the payment is slow.
- Building a queue with a single counter.

## Further reading

- [SeatGeek: a virtual waiting room with DynamoDB and Lambda](https://aws.amazon.com/blogs/architecture/build-a-virtual-waiting-room-with-amazon-dynamodb-and-aws-lambda-at-seatgeek/)
- [PostgreSQL: explicit locking](https://www.postgresql.org/docs/current/explicit-locking.html)
