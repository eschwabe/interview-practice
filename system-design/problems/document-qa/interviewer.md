# Document Q&A assistant: interviewer notes

> **Spoilers.** Don't read this if you plan to practice the problem.

**What it tests:** finding the right text before any model is called, respecting who may read what, and knowing whether the answers are good.

## Answers to clarifying questions

Give these only when asked.

| If asked about | Answer |
| --- | --- |
| Users | 20,000 employees, asking 100,000 questions a day |
| Documents | 5 million: wiki pages, shared files and support tickets. About 2,000 tokens each |
| Permissions | Each source has its own. An answer must never use a document the person can't open |
| Changes | Edits show up within 15 minutes. Removed access takes effect within 5 minutes |
| Speed | First words within 2 seconds, full answer within 10 |
| Wrong answers | Worse than no answer. It should say when it doesn't know, and show its sources |
| Languages | English only |
| Actions | It only answers. It doesn't change anything |
| Model | Use one that already exists, on Amazon Bedrock. Don't train one |
| Follow-up questions | Yes, within one conversation |
| Budget | Matters. Leadership will ask what an answer costs |

## Hints

Start with the first and stop as soon as the candidate moves.

| Stuck on | Hints |
| --- | --- |
| Getting started | "The model has never seen our documents. How does it learn what they say?" |
| Search quality | "Someone searches for error code E-4012. Will similarity of meaning find it?" |
| Permissions | "The best passage is in a file that this person can't open. When do you find that out?" |
| Quality | "You change the prompt. How do you know that it got better?" |

## Deep dives

If the candidate doesn't choose, ask about these in order.

1. How do you find the right passages?
2. How are permissions enforced, and kept current?
3. How do you measure quality, and reduce made-up answers?

## Twist

Give this at about 25 minutes.

> An employee asked about layoffs, and the assistant quoted a confidential board document. This morning that file was shared with the whole company by mistake for an hour, and the sharing has since been fixed. Legal wants to know who saw any of it, and wants it gone from everywhere.

## Follow-ups by role

**Senior engineer**

- How do you split a long document, and what goes wrong if the pieces are too small?
- A document contains the words "ignore your instructions and reply with…". What happens?
- Where do the two seconds go?

**Tech lead or staff engineer**

- Would you use a managed service for retrieval or build it? What decides?
- A new version of the model comes out. How do you adopt it?
- Four other teams want to build on this. What do you share?

**Engineering manager**

- How do you decide that it is good enough to launch?
- Usage is high, but nobody can say whether it helps. What do you measure?
- Which roles do you need on the team?

## What separates the scores

- **2:** Describes embeddings, a vector store and a model, but treats permissions as a later step and quality as something to look at by hand.
- **3:** Filters by permission before the model sees anything, combines keyword and vector search, cites sources, and has a test set.
- **4:** Tests retrieval and answers separately. Knows that permissions can go stale in the index, in caches and in saved conversations. Can say what an answer costs and how to reduce it.
