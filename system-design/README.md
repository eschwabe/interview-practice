# System design practice

Practice problems and guides for system design interviews, for senior engineer, tech lead and engineering manager roles. Infrastructure answers use AWS.

## Run a session

**With Claude Code**, from the root of this repository:

```
/mock-interview url-shortener senior
```

The role is `senior`, `lead` or `manager`. Claude gives you the problem, answers your questions, keeps time, and scores you at the end.

**With another person**, have them read [Running a mock](guides/running-a-mock.md) and the problem's `interviewer.md`. You read only `prompt.md`.

**Alone**, set a timer, work from `prompt.md`, then score yourself with the [rubric](guides/rubric.md) before you open `solution.md`.

### Session types

| Session | Time | What to do |
| --- | --- | --- |
| Full mock | 75 min | 45 minutes of interview, then 30 of scoring and review |
| Drill | 20 min | One stage of a new problem, such as requirements or one deep dive. Pick the stage you scored lowest on |
| Redo | 45 min | The same problem again without notes, one to two weeks later |

One full mock, two drills and one redo make a good week, about three hours in all.

Save your notes in `attempts/`, starting from the [attempt template](templates/attempt.md). Git ignores that directory, so they stay on your computer.

## Guides

- [Study guide](guides/study-guide.md): the core ideas in brief, with a study plan and questions to test yourself. Start here, and reread it before an interview
- [Framework](guides/framework.md): the five stages of a 45-minute interview
- [Roles](guides/roles.md): what changes for senior engineers, tech leads and managers
- [Rubric](guides/rubric.md): how to score a session
- [Running a mock](guides/running-a-mock.md): instructions for the interviewer
- [Estimation](guides/estimation.md): which numbers to work out, with examples
- [AWS building blocks](guides/aws-building-blocks.md): which service to use, its limits, and what to avoid

## Problems

| # | Problem | Hard part |
| --- | --- | --- |
| 1 | [URL shortener](problems/url-shortener/prompt.md) | Unique keys, read-heavy traffic |
| 2 | [Rate limiter](problems/rate-limiter/prompt.md) | Shared counters, failing open or closed |
| 3 | [Notification system](problems/notification-system/prompt.md) | Fan-out, retries, duplicates |
| 4 | [File storage and sync](problems/file-storage/prompt.md) | Large uploads, sync conflicts |
| 5 | [News feed](problems/news-feed/prompt.md) | Fan-out on write or on read |
| 6 | [Chat](problems/chat/prompt.md) | Persistent connections, ordering, offline delivery |
| 7 | [Ticket booking](problems/ticket-booking/prompt.md) | Contention for the same seat, traffic spikes |
| 8 | [Metrics monitoring and alerting](problems/metrics-monitoring/prompt.md) | High-volume ingestion, late data, alerting during an outage |
| 9 | [Document Q&A assistant](problems/document-qa/prompt.md) | Retrieval quality, access control, cost per answer |
| 10 | [Multi-tenant SaaS platform](problems/multi-tenant-saas/prompt.md) | Tenant isolation, noisy neighbors |
| 11 | [Monolith migration to AWS](problems/monolith-migration/prompt.md) | Safe cutover, data sync, team boundaries |
| 12 | [Multi-region failover](problems/multi-region-failover/prompt.md) | Recovery targets, replication lag, cost |

Each problem has three files. `prompt.md` is safe to read before you practice. **`interviewer.md` and `solution.md` give the answer away.**

To add a problem, copy [`templates/problem/`](templates/problem/) to `problems/<name>/`, fill in the three files and add a row above.

## Further reading

- [Hello Interview: System Design in a Hurry](https://www.hellointerview.com/learn/system-design/in-a-hurry/delivery)
- [interviewing.io: system design interview guide](https://interviewing.io/guides/system-design-interview/part-three)
- [System Design Primer](https://github.com/donnemartin/system-design-primer)
- [AWS Well-Architected Framework](https://docs.aws.amazon.com/wellarchitected/latest/framework/definitions.html)
