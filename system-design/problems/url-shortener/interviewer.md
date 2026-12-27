# URL shortener: interviewer notes

> **Spoilers.** Don't read this if you plan to practice the problem.

**What it tests:** creating unique keys without a bottleneck, and serving a very read-heavy workload while still counting clicks and disabling links quickly.

## Answers to clarifying questions

Give these only when asked.

| If asked about | Answer |
| --- | --- |
| Users | Signed-in customers create links. Anyone can open one |
| Volume | 100 million new links and 10 billion redirects a month. Peaks reach ten times the average |
| Redirect speed | Under 100 ms at the 99th percentile, measured at our servers or edge |
| Availability | 99.99% for redirects. Creating links can be down for longer |
| Custom names | Yes, such as `/spring-sale`. First come, first served |
| Expiry | Optional, set by the creator. Otherwise links last five years |
| Editing | The destination can't change after creation |
| Click counts | Clicks per link per hour. A few minutes late and slightly off is fine |
| Duplicate addresses | Shortening the same address twice may give two links |
| Regions | One AWS Region, with users worldwide |
| Abuse | Assume some people will shorten harmful addresses. We need to be able to disable a link |

## Hints

Start with the first and stop as soon as the candidate moves.

| Stuck on | Hints |
| --- | --- |
| Creating codes | "How long does the code need to be?" Then: "What happens if two servers pick the same one?" |
| Read load | "How do reads compare with writes?" Then: "Does every redirect need to reach your database?" |
| Click counts | "What does it cost to update a counter on every redirect?" Then: "Who already sees every request?" |

## Deep dives

If the candidate doesn't choose, ask about these in order.

1. How are codes created, and what guarantees they are unique?
2. How do redirects stay fast and available at peak?
3. How are clicks counted without slowing down redirects?

## Twist

Give this at about 25 minutes.

> One of our links will be shown in a live television broadcast. We expect 50,000 requests a second for that one link. Separately, our abuse team now needs any link to stop working everywhere within one minute of being disabled.

The two parts pull against each other: longer caching helps the first and hurts the second.

## Follow-ups by role

**Senior engineer**

- What happens to redirects if the database is unavailable for five minutes?
- A client's request to create a link times out and it retries. What happens?
- What is your partition key, and when would it become a problem?

**Tech lead or staff engineer**

- Two teams will own this. Where do you split it, and what is the contract between them?
- We have an existing shortener with 500 million links on one MySQL server. How do you move to this design without breaking a link?
- We want to run in a second Region next year. Which decision today makes that easier or harder?

**Engineering manager**

- You have four engineers and one quarter. What do you launch, and what do you leave out?
- A strong engineer on your team wants to build a dedicated key-generation service. How do you respond?
- What pages the on-call engineer at 3 a.m., and what waits until morning?

## What separates the scores

- **2:** Has a working create and redirect path, but adds a cache or queue without a reason, or increments a counter in the database on every redirect.
- **3:** Sizes the code with arithmetic, handles collisions with a conditional write, keeps counting off the redirect path, and explains the choice of 301 or 302.
- **4:** Notices that caching works against disabling links and click counts before the twist, and sets the cache time to fit. Knows the limit for a single hot key.
