# Rubric

Score five signals from 1 to 4. A 3 is a hire. Judge against the [role](roles.md) being practiced: a 3 for a tech lead takes more than a 3 for a senior engineer.

The signals and four-level scale follow [Exponent's rubric](https://www.aced.io/courses/software-engineering/system-design-interviews/system-design-interview-rubric). The descriptions are written for this repository.

| Signal | 1: Missing | 2: Weak | 3: Strong | 4: Very strong |
| --- | --- | --- | --- | --- |
| **Requirements** | Starts designing without asking | Asks, but targets stay vague or scope keeps growing | Agrees on scope and measurable targets, and uses them later | Finds a requirement that changes the design and wasn't hinted at |
| **Design and trade-offs** | Design doesn't satisfy the features | Works, but choices have no reasons | Each choice has a reason and a rejected alternative | Also says what would reverse each choice |
| **Scalability** | No idea where load falls | Adds caches or shards without finding the bottleneck | Finds the bottleneck with a number and fixes it | Handles uneven load and explains when the fix stops working |
| **Reliability** | Assumes nothing fails | Mentions replicas or retries in general | Walks through specific failures and what users see | Also limits how far a failure spreads and plans recovery |
| **Communication** | Hard to follow, ignores hints | Clear in parts, needs steering | Organized, checks in, uses hints | Leads the discussion and adapts quickly to a twist |

## How to score

1. Score each signal on its own, and write down one thing that was said or drawn as evidence. No evidence means no more than a 2.
2. Don't average. The overall result is usually the lowest score among the signals that matter most for the problem.
3. Pick the three biggest gaps and turn each into a drill.
