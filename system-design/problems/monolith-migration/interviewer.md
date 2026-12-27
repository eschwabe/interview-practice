# Monolith migration to AWS: interviewer notes

> **Spoilers.** Don't read this if you plan to practice the problem.

**What it tests:** moving a running business in safe, reversible steps, and resisting the urge to rebuild everything on the way.

## Answers to clarifying questions

Give these only when asked.

| If asked about | Answer |
| --- | --- |
| Why move | The data center contract ends in 18 months. The business also wants faster changes to search and checkout |
| The application | Ten years old, in Java, on 40 servers. One release a week, which often fails |
| The database | One Oracle database, 8 TB, with 400 stored procedures |
| Traffic | 3,000 requests a second at peak. A page makes about 100 database queries |
| Busy season | November and December bring 40% of yearly sales. No risky changes then |
| Downtime | At most 30 minutes, at night, for each planned switch |
| Team | 60 engineers in 8 teams. A few have used AWS |
| Connection | We can get a 1 Gbps private link to AWS |
| Distance | About 10 ms round trip between the data center and the AWS Region |
| Other systems | A warehouse system and a finance system read the database directly every night |
| Today's date | Assume it is January |
| Missing the deadline | Extending the contract is possible, but very expensive |

## Hints

Start with the first and stop as soon as the candidate moves.

| Stuck on | Hints |
| --- | --- |
| Priorities | "If you could finish only one thing in 18 months, what must it be?" |
| Moving in parts | "You move the application and leave the database behind. What happens to a page load?" |
| The database | "How do you move 8 TB with 30 minutes of downtime?" |
| Going back | "It is an hour after the switch, and checkout is failing. What now?" |

## Deep dives

If the candidate doesn't choose, ask about these in order.

1. In what order do things move, and why?
2. How does the database move, and how do you go back?
3. How do you take the first service out of the monolith?

## Twist

Give this at about 25 minutes.

> It is September. Rehearsals show that 0.1% of orders don't match between the old and new databases. And the data center's owner has just been sold: we must be out four months early, in 14 months from the start instead of 18.

## Follow-ups by role

**Senior engineer**

- How do you prove that two copies of an 8 TB database match?
- The search service needs product data that the monolith owns. How does it get it?
- What do you test before the switch that you can't test afterwards?

**Tech lead or staff engineer**

- How many services should this become? How do you choose the lines?
- A team wants to rewrite its part in a new language during the move. What do you say?
- What must exist in AWS before the first workload arrives?

**Engineering manager**

- How do you keep shipping features during an 18-month migration?
- Which skills are missing, and how do you get them?
- How do you report progress to executives so that bad news arrives early?

## What separates the scores

- **2:** Starts by splitting the monolith into microservices, or describes the target without the steps to reach it.
- **3:** Moves first and improves later, keeps the application near its database, rehearses, and can go back at each step.
- **4:** Plans around the busy season, finds the hidden readers of the database, and says what to cut if time runs out.
