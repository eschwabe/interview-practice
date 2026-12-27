# News feed: interviewer notes

> **Spoilers.** Don't read this if you plan to practice the problem.

**What it tests:** choosing between doing work when people post and doing it when people read, and seeing that one choice doesn't suit every account.

## Answers to clarifying questions

Give these only when asked.

| If asked about | Answer |
| --- | --- |
| Users | 200 million accounts, 50 million active each day |
| Reading | Each active person opens the feed about 10 times a day. Peaks are five times the average |
| Posting | 10 million posts a day |
| Followers | 200 on average. The largest account has 30 million |
| Following | At most 5,000 accounts |
| Speed | The first page loads in under 300 ms at the 99th percentile |
| Freshness | Followers see most posts within 10 seconds. Authors see their own at once |
| Order | Newest first |
| Content | Text with images. Assume image upload and delivery exist |
| Private accounts | Yes. Only approved followers may see their posts |
| Deleted posts | Must disappear from feeds quickly |
| Regions | One Region |

## Hints

Start with the first and stop as soon as the candidate moves.

| Stuck on | Hints |
| --- | --- |
| Slow reads | "Someone follows 2,000 accounts. What does opening the app cost?" Then: "Could any of that be done earlier?" |
| Large accounts | "An account with 30 million followers posts. How much work is that?" |
| What to store | "What do you copy into each feed: the post, or something smaller?" |

## Deep dives

If the candidate doesn't choose, ask about these in order.

1. When is a feed built: on posting, on reading, or both?
2. What happens when the largest account posts?
3. Where do feeds live, and what if that store loses data?

## Twist

Give this at about 25 minutes.

> The product team wants the feed ordered by how likely you are to enjoy each post, not by time. Meanwhile, an account with 30 million followers has just deleted a post, and it must be gone from every feed within 10 seconds.

## Follow-ups by role

**Senior engineer**

- How does paging work while new posts keep arriving?
- Someone follows a new account. What appears in their feed, and when?
- What is the partition key for posts, and when does it get hot?

**Tech lead or staff engineer**

- Where is the line between a normal account and a large one, and who moves it?
- The ranking team wants to ship every day. What contract do you give them?
- How would you move from a feed built on reading to this one without an outage?

**Engineering manager**

- What is the simplest feed you would launch with a million users?
- The feed costs twice its budget. Which questions do you ask first?
- Ranking improves time spent but raises complaints. How do you decide?

## What separates the scores

- **2:** Picks one approach for everyone, or notices large accounts only when told.
- **3:** Combines both approaches with a reason and a number, stores post IDs rather than copies, and can rebuild a lost feed.
- **4:** Skips work for people who aren't active, and shows why checking posts at read time makes deletion, privacy and unfollowing simple.
