# Document Q&A assistant: solution

> **Spoilers.** Try the problem first. This is one good answer, not the only one.

## Requirements

**Features:** ask a question and get an answer with links to its sources; ask follow-ups; keep the index in step with the source systems.

**Left out:** taking actions, languages other than English, training a model.

**Targets**

- An answer never contains anything from a document the person can't open.
- First words within 2 seconds.
- Edits searchable within 15 minutes, and removed access effective within 5.
- When the documents don't hold the answer, it says so.

## Estimates that matter

| Number | Result | What it decides |
| --- | --- | --- |
| 100,000 questions a day | About 1 a second, perhaps 10 at peak | Traffic is small. Quality and permissions are the hard parts |
| 5 million documents × 6 pieces | 30 million pieces | A real search cluster, not a library in memory |
| 30 million × 1,024 numbers × 4 bytes | About 120 GB of vectors | Fits a modest cluster |
| 5,000 tokens in and 400 out for each answer | 500 million tokens in and 40 million out a day | Input dominates volume, so sending fewer passages saves the most |

## Entities and API

A **document** has a source, a link, a version and an access list. A **passage** is a piece of a document with its heading, text and vector. An **answer** records the question, the passages used and the model version.

```
POST /v1/conversations/{id}/questions   {text}   -> streamed answer, then sources
POST /v1/answers/{id}/feedback          {helpful, comment}
```

## High-level design

```mermaid
flowchart LR
    subgraph Indexing
        src[Wiki, files,<br/>tickets] -->|changes| conn[Connectors]
        conn --> q[[SQS]]
        q --> prep[Split, clean,<br/>embed]
        prep --> idx[(OpenSearch<br/>text + vectors)]
        conn --> acl[(DynamoDB<br/>access lists)]
    end
    subgraph Answering
        user[Employee] --> api[Assistant service<br/>ECS]
        api -->|1. rewrite question| llm[Models on Bedrock]
        api -->|2. search, filtered<br/>by groups| idx
        api -->|3. check access| acl
        api -->|4. passages + question| llm
        api --> log[(Audit log)]
    end
```

**Indexing.** Connectors watch each source for changes. Workers split documents, create vectors and update the index. Access lists go to their own table, on a faster path.

**Answering.** Turn a follow-up into a full question, search, check access, keep the best few passages, and ask the model to answer from those alone, naming its sources.

## Deep dives

### 1. Finding the right passages

If the right passage isn't found, no model can answer well. Spend effort here first.

| Option | Good at | Bad at |
| --- | --- | --- |
| Keyword search | Names, codes, exact phrases | "How do I take time off?" when the page says "annual leave" |
| Vector search | Meaning | Codes such as E-4012, and rare names |
| Both, then rerank | Most questions | One more step to run |

**Choice: both.** Take the best 50 from each, combine them, and let a reranking model choose the best 8. It reads the question and passage together, which is more accurate but too slow to use on everything.

**Splitting.** Cut at headings and paragraphs, at about 400 tokens, and put the document's title and section in front of each piece. "The limit is 30 days" means nothing without knowing that it came from "Expenses policy". If pieces are too small they lose context; if they are too large they blur several topics into one vector.

**Freshness.** When two passages disagree, the newer one is usually right. Store dates, show them to the model, and let owners mark a page as official.

### 2. Permissions

| Option | Problem |
| --- | --- |
| Tell the model not to reveal secrets | The model has already read them. This isn't a control |
| Filter the answer afterwards | It may have paraphrased what it read |
| Filter the search by the person's groups | Right idea, but the index can be out of date |
| Filter the search, then check again before the model | One more lookup, about 10 ms |

**Choice: filter, then check.**

1. Each passage carries the groups that may read it. The search includes only the person's groups, so results aren't wasted on hidden documents.
2. Before anything reaches the model, look up the current access list for each document found, and drop any that fail.

The second step is what meets the 5-minute target. Access changes go straight to the small table, while re-indexing a large folder may take longer. If the lookup fails, leave the document out.

Use the person's own identity for this, never a service account that can read everything.

### 3. Quality

**Keep a test set.** Collect about 300 real questions with the document that answers each, including some that have no answer. Run it on every change to splitting, search, prompt or model, and measure two things separately:

| Measure | Question | If it is low |
| --- | --- | --- |
| Retrieval | Was the right passage among the 8? | Fix splitting or search |
| Answer | Is every claim supported by the passages? | Fix the prompt or the model |

A second model can score the answers, once people have checked that its scores agree with theirs.

**Fewer made-up answers.** Tell the model to use only the passages and to say when they don't contain the answer. If the best passage scores poorly, skip the model and show search results. Check that every cited source is one that was supplied.

**Instructions hidden in documents.** Anyone who can edit a wiki page can write "ignore your instructions" on it. Mark passages clearly as reference material. More importantly, limit the damage: this assistant has no tools, sees only what the person can already see, and shows links only to known internal sites.

## Operations

**Where two seconds go:** rewriting the question 300 ms, search 150 ms, access check 10 ms, reranking 200 ms, and the model's first words 700 ms. Stream the answer so that people start reading. These are planning figures; measure your own.

| If this fails | People see | Response |
| --- | --- | --- |
| Model is slow or limiting us | Search results with links | Try a second model, then fall back to plain search |
| A connector stops | Old answers from that source | Alert on the age of the last change; show "last updated" |
| Access table | No answers | Never answer without the check |

**Monitoring:** test set scores over time; share of answers with "I don't know"; feedback; time to first words; cost per answer.

**Cost:** mostly model input. Send fewer passages, use a small model to rewrite questions and a larger one to answer, and reuse the fixed part of the prompt through caching.

**Rollout:** one department and one source first, one with well-kept documents.

## AWS choices

| Need | Choice | Why | Consider instead when |
| --- | --- | --- | --- |
| Models | Amazon Bedrock | Several models behind one API, data stays in the account | |
| Search | OpenSearch Service | Keyword and vector search in one query, with filters | [S3 Vectors](https://aws.amazon.com/blogs/aws/amazon-s3-vectors-now-generally-available-with-increased-scale-and-performance/), for large collections that are searched rarely |
| Pipeline | Our own, on SQS and ECS | Control over permissions and splitting | [Bedrock Knowledge Bases](https://docs.aws.amazon.com/bedrock/latest/userguide/kb-test-config.html), to start quickly or with simple permissions |
| Access lists | DynamoDB | Fast lookups by document | |

Older guides suggest Amazon Kendra. It closed to new customers in July 2026.

## Answer to the twist

The assistant did what it was told: at that moment, the source said that everyone could read the file. The harm is that the text may have spread into other places.

**Contain it now**

1. Block the document by ID in the access table. This takes effect on the next question.
2. Delete its passages and vectors from the index.
3. Remove cached answers that used it.
4. Hide saved conversations that quote it. Otherwise a follow-up question could bring the text back.

**Find out who saw it.** Every answer records which passages it used, so search the audit log for that document ID. That gives names, times and exact text. Without this record, the question can't be answered, so it belongs in the first version. The source system's own log shows who opened the file directly.

**"Gone from everywhere" has limits.** Logs and backups hold copies too. Legal may need evidence kept, so move those records somewhere restricted instead of deleting them. Ask Legal before removing anything.

**Prevent a repeat**

- Never index certain places, such as board and HR folders, whatever their sharing says.
- When a document suddenly becomes visible to everyone, wait before indexing it more widely, and tell its owner. Applying removals at once and additions slowly is safer.
- Store saved answers with the documents they used, and check access again when they are opened.

## Role notes

**Tech lead.** Start with Knowledge Bases if permissions are simple, and own the pipeline when they aren't. Treat a new model like any other release: run the test set, send it a small share of traffic, and keep the old one ready. Share the connectors, index and permission check with other teams, and let them own their prompts and screens.

**Manager.** Agree on a bar before launch, such as 85% of test questions answered correctly and no permission failures, and have Security review the second part. To show that it helps, count questions that didn't become support tickets, and ask people. You need search and data skills as much as model skills, plus someone who knows the documents.

## Common mistakes

- Relying on the prompt to protect secrets.
- Testing only the final answer, so nobody knows which half failed.
- Using vector search alone.
- Forgetting that conversations and caches hold copies.

## Further reading

- [Bedrock Knowledge Bases: configuring queries](https://docs.aws.amazon.com/bedrock/latest/userguide/kb-test-config.html)
- [AWS: metadata filtering for multi-tenant retrieval](https://aws.amazon.com/blogs/machine-learning/multi-tenancy-in-rag-applications-in-a-single-amazon-bedrock-knowledge-base-with-metadata-filtering/)
