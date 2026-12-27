# Chat: solution

> **Spoilers.** Try the problem first. This is one good answer, not the only one.

## Requirements

**Features:** one-to-one and group messages; history on every device; delivery after being offline; read marks and online status.

**Left out:** calls, search, media storage, end-to-end encryption.

**Targets**

- Under 500 ms from sender to connected receiver at the 99th percentile.
- A message marked "sent" is never lost.
- Everyone in a conversation sees the same order.
- Messages keep flowing even if online status doesn't.

## Estimates that matter

| Number | Result | What it decides |
| --- | --- | --- |
| 2 billion messages a day | About 23,000 a second, 100,000 at peak | A partitioned store |
| 200 bytes each | 400 GB a day, about 146 TB a year | History keeps growing, so storage must grow without redesign |
| 10 million connections, at 50,000 a server | 200 servers | Connections, not messages, set the size of the front tier |
| 10 million connections renewed every 2 hours | About 1,400 new ones a second | Above API Gateway's default of 500 |

## Entities and API

A **conversation** has members and the number of its last message. A **message** has a conversation, a number, a sender, text and the sender's own ID for it. A **cursor** is the last number a device has received in a conversation.

Over the socket:

```
client -> server   send     {conversation, client_id, text}
server -> client   sent     {client_id, number}
server -> client   message  {conversation, number, sender, text}
client -> server   read     {conversation, number}
```

Over HTTP, for catching up and history:

```
POST /v1/sync                               {cursors: {conversation: number}}  -> what changed
GET  /v1/conversations/{id}/messages?after= | before=
```

## High-level design

```mermaid
flowchart LR
    a[Sender] <-->|WebSocket| g1[Connection server<br/>ECS]
    b[Receiver] <-->|WebSocket| g2[Connection server<br/>ECS]
    g1 --> msg[Message service<br/>ECS]
    msg -->|1. save| db[(DynamoDB<br/>messages)]
    db -->|2. stream| del[Delivery workers]
    del -->|3. where is each member?| reg[(ElastiCache for Valkey<br/>user to server)]
    del -->|4. deliver| g2
    del -->|not connected| push[Push notifications]
```

1. The sender's connection server passes the message to the message service, which gives it a number and saves it.
2. Only then does the sender see "sent".
3. Delivery workers read the change stream, look up which servers hold each member's connections, and pass the message on.
4. Members with no connection get a push notification.

If step 3 or 4 fails, nothing is lost. The device finds the message when it next catches up.

## Deep dives

### 1. Holding connections

| Option | For | Against |
| --- | --- | --- |
| API Gateway WebSocket | Nothing to run | [Connections end after 2 hours, and new ones default to 500 a second](https://docs.aws.amazon.com/apigateway/latest/developerguide/apigateway-execution-service-websocket-limits-table.html). You also pay per message, which adds up at 2 billion a day |
| Our own servers behind a Network Load Balancer | Long connections, lower cost at this size | We handle deployment, draining and reconnection |

**Choice: our own,** at this scale. For a product with 100,000 users, choose API Gateway.

Keep these servers simple. They hold sockets and pass messages on, and business rules live elsewhere. The less they change, the less often a release has to disconnect 50,000 people.

The registry of who is connected where lives in memory with a short expiry, refreshed by each connection's heartbeat. If it is wrong, delivery misses, and catching up repairs it.

### 2. Order and catching up

Device clocks disagree, so the server decides the order. Each conversation numbers its messages 1, 2, 3 and so on.

| Option | For | Against |
| --- | --- | --- |
| Server timestamps | Simple | Two messages can share one, and servers' clocks differ slightly |
| Increase a counter, then save the message | Quick | 8 can be saved before 7. A device that catches up in between records 8 and never asks for 7 |
| Save as "last number + 1", only if that number is free | No gaps, ever | Two senders at once means one retries |

**Choice: the third.** The write to DynamoDB is conditional: *put message 42 if there is no message 42*. If someone got there first, try 43. Within one conversation, even 20 messages a second causes few retries.

Because there are no gaps, one number describes everything a device has. Catching up is "give me everything after 41", and receiving 43 without 42 tells the device to ask. Read marks are the same idea: one number per member, not a mark on every message.

### 3. What "sent" means

The phone creates an ID for each message before sending. The service saves the message and a record of that ID in one transaction. If the phone never hears back and sends again, the second attempt finds the ID and returns the original number.

So the promise is: saved once, delivered at least once, and shown once, because the device ignores numbers it already has.

### 4. Presence

Online status changes far more often than messages arrive, and nobody is harmed if it is a minute late. Keep it in memory with a 60-second expiry. Send updates only for conversations open on someone's screen. When the system is under pressure, turn it off first.

## Operations

| If this fails | People see | Response |
| --- | --- | --- |
| One connection server | A short reconnect | Devices reconnect elsewhere and catch up |
| Registry | Slower delivery | Deliver by catching up; push still works |
| Message store | "Sending…" | The app keeps the message and retries with the same ID |

**Monitoring:** time from saved to delivered; share of sends that fail; connection count by zone; how often devices find gaps. Send test messages between test accounts all day, because users notice trouble before averages do.

**Deployment:** drain one server at a time. Ask its devices to reconnect at a random moment over several minutes.

**Cost:** connection servers and deliveries. Group messages multiply: one message to 1,000 people is 1,000 deliveries.

## AWS choices

| Need | Choice | Why | Consider instead when |
| --- | --- | --- | --- |
| Messages | DynamoDB, key = conversation, sort = number | Conditional writes, range reads, change stream | Cassandra or ScyllaDB, if the team knows them. [Discord does this](https://discord.com/blog/how-discord-stores-trillions-of-messages) |
| Connections | ECS behind a Network Load Balancer | Long-lived sockets | API Gateway WebSocket, at smaller scale |
| Registry and presence | ElastiCache for Valkey | Fast, expires by itself, safe to lose | |
| Push | SNS mobile push | One interface to Apple and Google | |

## Answer to the twist

**Channels with two million followers.** Delivering one post to two million people through the registry would swamp the workers. Turn it around: each connection server subscribes to the channels its connected users have open, receives a post once, and hands it to them. That is at most 200 deliveries per post. Everyone else sees the post when they open the channel. [Slack's design](https://slack.engineering/real-time-messaging/) works this way, with servers that subscribe to channels.

A popular channel is also read heavily, so cache its recent messages and combine identical reads.

**The reconnect storm.** A third of 10 million is 3.3 million phones. If all return within a minute, that is 55,000 connections a second, each asking to catch up. Fix it on both sides:

- **Devices** wait a random time before reconnecting, and longer after each failure. This must already be in the installed app, so it belongs in the first release.
- **Servers** limit new connections and refuse the rest early and cheaply, with a time to retry.
- **Capacity:** the two remaining zones must hold everyone, so run each zone below two thirds full.
- **Catching up** is one request for all conversations, limited to the most recent ones. Older history waits until someone opens it.

## Role notes

**Tech lead.** Split into connections, messages and delivery. The message format and numbering are the contract between them. For future encryption, never let servers depend on reading the text: keep search, previews and moderation behind clear interfaces now. Device identity also matters, since keys belong to devices, not people.

**Manager.** Measure the share of messages delivered within a second, and success of test messages. If the team is woken twice a week, treat that as the top project: list the last ten alerts, delete those that needed no action, and fix the causes of the rest before adding features.

## Common mistakes

- Treating a socket write as proof of delivery.
- Ordering by the phone's clock.
- Saying "sent" before the message is saved.
- Giving presence the same importance as messages.

## Further reading

- [Slack: real-time messaging](https://slack.engineering/real-time-messaging/)
- [Discord: how we store trillions of messages](https://discord.com/blog/how-discord-stores-trillions-of-messages)
- [API Gateway: WebSocket quotas](https://docs.aws.amazon.com/apigateway/latest/developerguide/apigateway-execution-service-websocket-limits-table.html)
