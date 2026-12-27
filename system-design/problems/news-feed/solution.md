# News feed: solution

> **Spoilers.** Try the problem first. This is one good answer, not the only one.

## Requirements

**Features:** publish a post; read a feed of posts from followed accounts, newest first; follow and unfollow.

**Left out:** likes, comments, search, image processing.

**Targets**

- The first page loads in under 300 ms at the 99th percentile.
- Most posts reach followers within 10 seconds, and authors see their own at once.
- A post is never shown to someone who isn't allowed to see it.
- Availability matters more than perfect freshness.

## Estimates that matter

| Number | Result | What it decides |
| --- | --- | --- |
| 50 million people × 10 reads | 500 million a day: about 5,800 a second, 29,000 at peak | Reads must be cheap |
| 10 million posts a day | About 120 a second | Writing posts is easy |
| Each post × 200 followers | 2 billion feed entries a day: about 23,000 a second, 116,000 at peak | Doing the work at posting time is affordable on average |
| One post × 30 million followers | Over 4 minutes at that peak rate | Not affordable for the largest accounts |
| 50 million feeds × 500 entries × 16 bytes | 400 GB before overhead | Fits in an in-memory cluster, if only for active people |

## Entities and API

A **post** has an ID, author, text, images and time. A **follow** links two accounts. A **feed** is a list of post IDs for one person. IDs increase with time, so sorting by ID is sorting by age.

```
POST   /v1/posts                  {text, image_ids}  -> 201 {post_id}
DELETE /v1/posts/{id}
GET    /v1/feed?before=<post_id>&limit=20            -> posts, next cursor
PUT    /v1/following/{account_id}
DELETE /v1/following/{account_id}
```

The cursor is a post ID, not a page number. New posts arriving at the top don't shift the next page.

## High-level design

```mermaid
flowchart LR
    app[App] --> api[Post service<br/>ECS]
    app --> feed[Feed service<br/>ECS]
    api --> posts[(DynamoDB<br/>posts)]
    posts -->|stream| split[Fan-out splitter<br/>Lambda]
    split --> q[[SQS<br/>follower batches]]
    q --> workers[Fan-out workers<br/>ECS]
    follows[(DynamoDB<br/>follows)] --> split
    follows --> workers
    workers --> feeds[(ElastiCache for Valkey<br/>feeds of post IDs)]
    feed --> feeds
    feed -->|large accounts,<br/>full posts| cache[(ElastiCache<br/>recent posts)]
    cache --> posts
```

**Post.** The service saves the post and returns. The table's change stream starts the fan-out, so a saved post always gets one.

**Fan out.** For a normal account, a splitter divides the followers into batches, and workers add the post's ID to each active follower's feed. For a large account, nothing is copied.

**Read.** The feed service takes IDs from the person's feed, merges in recent posts from the large accounts they follow, loads the posts in one batch, drops any that they may not see, and returns 20.

## Deep dives

### 1. When to build the feed

| Option | For | Against |
| --- | --- | --- |
| On reading: query every followed account | No copies, always correct | Up to 5,000 queries for one page |
| On posting: copy the ID into each follower's feed | A read is one lookup | One post can mean 30 million writes |
| Both, by size of account | Cheap reads, and work stays bounded | Two paths to build and test |

**Choice: both.** Copy for accounts with up to about 100,000 followers, and merge at read time above that. People follow few very large accounts, so the merge adds a handful of lookups. Those lists are the same for everyone, so they cache very well.

The threshold is a setting. Raise it if the merge slows reads, and lower it if queues fall behind after big posts.

[Twitter described the same trade-off](https://highscalability.com/the-architecture-twitter-uses-to-deal-with-150m-active-users/) and its move to merging the largest accounts at read time.

**Skip inactive people.** Of 200 million accounts, 50 million open the app each day. Keep feeds only for people active in the last 30 days. When someone returns after longer, build the feed once by reading, then keep it.

### 2. Storing feeds

Each feed is a sorted set of post IDs, cut to the newest 500. Almost nobody scrolls further. Those who do get older posts from the slower read-time path.

**Store IDs, not posts.** A copied post would need 200 edits when it changes. With IDs, the post lives in one place, and every read checks its current state.

**Losing data is acceptable.** The feed store is a copy that can be rebuilt from posts and follows. Replicas handle a failed node. If a whole shard is lost, rebuild feeds as people open them, and limit how many rebuild at once so that the posts table isn't overwhelmed.

### 3. Correctness at read time

Checking each post as it is read solves four problems in one place:

- a deleted post is missing, so skip it;
- a private account's post is hidden from anyone who isn't a follower now;
- an unfollowed account's posts are filtered out;
- a duplicate from a repeated fan-out job does nothing, because adding the same ID twice changes nothing.

Fetch 30 IDs to return 20, so that a few dropped posts don't leave a short page.

**Seeing your own post at once:** the app adds it locally, and the feed service always merges in the reader's own recent posts.

## Operations

| If this fails | People see | Response |
| --- | --- | --- |
| Fan-out falls behind | Older feeds | Alert on the age of the oldest batch; add workers |
| Feed store | Slower feeds | Build at read time for a limited share of requests; show the app's saved copy to the rest |
| One very popular post | Nothing | Hold hot posts in each server's memory for a few seconds |

**Monitoring:** time from posting to appearing in feeds; feed latency; share of reads that needed a rebuild.

**Cost:** memory for feeds is the largest item. Feed length and the definition of "active" control it directly.

**Rollout:** build feeds in the background and compare them with the old path before serving from them.

## AWS choices

| Need | Choice | Why | Consider instead when |
| --- | --- | --- | --- |
| Posts and follows | DynamoDB | Lookups by key, change stream | Aurora, below a few million users |
| Feeds | ElastiCache for Valkey | Sorted sets, about 1 ms | DynamoDB, if memory costs more than slower reads |
| Fan-out work | SQS and ECS | Batches can be retried on their own | |
| Images | S3 and CloudFront | Never through our servers | |

The follows table needs both directions: who I follow, and who follows me. Use the table for one and an index for the other. For a very large account, split the follower list across several keys, or its index partition gets hot.

## Answer to the twist

**Ranking.** The stored feed becomes a list of candidates instead of the final order. Take a few hundred IDs, including those from large accounts, score them, and return the best 20.

- Scoring must fit in the 300 ms. Give it a fixed budget, such as 100 ms, and fall back to newest first when it runs over.
- Paging changes. Scores move between requests, so save the ranked list for the session and page through that.
- Keep the newest-first path. It is the fallback, and it is the baseline for measuring whether ranking helps.

**Deleting.** Nothing needs to be removed from 30 million feeds. This account was never copied, and even for a normal account the feed holds only an ID. Mark the post deleted, and every later read skips it. The remaining risk is caches: keep hot posts in server memory for under 10 seconds, or publish the deletion to the servers. Images need a CDN invalidation too.

## Role notes

**Tech lead.** Ranking is a service that takes candidates and returns an order. With that contract, the ranking team can release daily and can't break the feed. To migrate, write to feeds first, compare them silently, then move readers a few percent at a time.

**Manager.** With a million users, build the feed at read time with a cache. It is far simpler and will last until reads get slow. Say what measurement would trigger the larger design. For the ranking dispute, agree beforehand which measure can veto a launch.

## Common mistakes

- Using one approach for every account.
- Copying whole posts into feeds.
- Doing fan-out for people who never come back.
- Paging by page number.

## Further reading

- [High Scalability: Twitter's timeline architecture](https://highscalability.com/the-architecture-twitter-uses-to-deal-with-150m-active-users/)
- [DynamoDB: designing partition keys](https://docs.aws.amazon.com/amazondynamodb/latest/developerguide/bp-partition-key-design.html)
