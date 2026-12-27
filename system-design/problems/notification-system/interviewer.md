# Notification system: interviewer notes

> **Spoilers.** Don't read this if you plan to practice the problem.

**What it tests:** keeping urgent messages fast while bulk ones flow, and reasoning honestly about duplicates when a third party does the sending.

## Answers to clarifying questions

Give these only when asked.

| If asked about | Answer |
| --- | --- |
| Channels | Mobile push, email and SMS |
| Volume | 50 million users, 200 million notifications a day |
| Kinds | Urgent (login codes, delivery updates) and marketing campaigns |
| Largest campaign | 20 million users, to be sent within 30 minutes |
| Speed | Login codes reach the provider within 5 seconds at the 99th percentile |
| Loss and duplicates | Never lose an accepted urgent message. A rare duplicate is acceptable |
| Preferences | Users can turn off each category and channel, and set quiet hours. Login codes ignore both |
| Sending | We use outside providers for all three channels. We don't run mail servers |
| Tracking | Teams want to see sent, delivered, failed and opened, for 30 days |
| Internal users | About 20 teams. They shouldn't be able to harm each other |
| Content | Teams use templates that we store |
| Regions | One Region |

## Hints

Start with the first and stop as soon as the candidate moves.

| Stuck on | Hints |
| --- | --- |
| Slow providers | "What does the caller wait for?" Then: "Where does the work sit in the meantime?" |
| Priority | "A campaign puts 20 million messages in your queue. Then someone tries to log in." |
| Duplicates | "Your worker calls the provider, then crashes. What does the next worker know?" |
| Campaigns | "Who turns one request into 20 million messages, and what if it stops halfway?" |

## Deep dives

If the candidate doesn't choose, ask about these in order.

1. How do login codes stay fast during a campaign?
2. What stops duplicates, and which can't be stopped?
3. What happens when a provider is slow, rejects requests or goes down?

## Twist

Give this at about 25 minutes.

> A campaign is going out with a wrong link. Four million of 20 million messages have been sent. Marketing wants it stopped within a minute. At the same moment, our SMS provider stops delivering in one country, where most people sign in with SMS codes.

## Follow-ups by role

**Senior engineer**

- A message has failed five times. Where is it now, and who finds out?
- A user turns off marketing email while a campaign is running. Do they still get it?
- How long does a queued login code stay worth sending?

**Tech lead or staff engineer**

- Twenty teams already send their own email. How do you move them over, and which goes first?
- One team's mistakes hurt everyone's email reputation. What do you put in place?
- Which parts would you let teams change without asking you?

**Engineering manager**

- Launch in one quarter with five engineers. Which channel and which kind of message come first?
- Marketing and security both say that their work is the priority. How do you decide?
- What do you promise the teams that depend on you, and how do you measure it?

## What separates the scores

- **2:** Has queues and workers, but one queue for everything, or claims exactly-once delivery.
- **3:** Separates urgent from bulk all the way through, makes processing safe to repeat, and has a plan for retries and dead letters.
- **4:** Explains the crash between sending and recording, and chooses differently for login codes and marketing. Drops messages that are too old to be useful.
