# Chat: interviewer notes

> **Spoilers.** Don't read this if you plan to practice the problem.

**What it tests:** managing millions of open connections, and promising order and delivery when devices come and go.

## Answers to clarifying questions

Give these only when asked.

| If asked about | Answer |
| --- | --- |
| Users | 50 million, with 10 million connected at peak |
| Volume | 2 billion messages a day, 100,000 a second at peak |
| Conversations | One to one, and groups of up to 1,000 people |
| Speed | Under 500 ms from sender to a connected receiver, at the 99th percentile |
| Order | Everyone in a conversation sees the same order |
| Offline | Messages wait, and the person gets a push notification |
| Loss | Once the sender sees "sent", the message is never lost |
| Devices | One person can use several. All should show the same history |
| History | Kept until deleted |
| Presence and receipts | Show online status and "read" marks. Approximate is fine for online status |
| Media | Assume an existing service stores files. Messages carry a link |
| End-to-end encryption | Not in this version |
| Regions | One Region |

## Hints

Start with the first and stop as soon as the candidate moves.

| Stuck on | Hints |
| --- | --- |
| Finding the receiver | "Ana and Ben are connected to different servers. How does the message cross?" |
| Order | "Two people send at the same moment. Who decides which came first?" |
| Missed messages | "Ben's train goes through a tunnel. How does his phone know what it missed?" |
| Retries | "Ana's phone never got the reply to 'send', so it sends again." |

## Deep dives

If the candidate doesn't choose, ask about these in order.

1. How are connections held and found?
2. How is order decided, and how does a device catch up?
3. What exactly does "sent" promise, and what happens on a retry?

## Twist

Give this at about 25 minutes.

> We are adding channels, where a few people post and up to two million follow. And last night a zone failed: a third of all connections dropped at once, and the reconnecting phones took the service down again.

## Follow-ups by role

**Senior engineer**

- What is the key for the messages table? What does loading older history cost?
- Which device state do you store on the server, and which on the device?
- How do you deploy a new version of a server that holds 50,000 open connections?

**Tech lead or staff engineer**

- Would you use a managed WebSocket service or run your own? What would change your mind?
- We must add end-to-end encryption in two years. Which decisions today would make that hard?
- Where do you split this between three teams?

**Engineering manager**

- Typing indicators, message search or group calls: which would you build next, and how do you choose?
- What do you measure to know that messaging works, before users complain?
- Your team is woken up twice a week. What do you do?

## What separates the scores

- **2:** Has WebSockets and a database, but relies on the socket for delivery or on device clocks for order.
- **3:** Saves before confirming, numbers messages within each conversation, and has devices catch up from the last number they saw.
- **4:** Shows why gaps in the numbers are dangerous, limits reconnect storms, and treats presence as less important than messages.
