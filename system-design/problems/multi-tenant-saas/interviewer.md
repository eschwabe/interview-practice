# Multi-tenant SaaS platform: interviewer notes

> **Spoilers.** Don't read this if you plan to practice the problem.

**What it tests:** deciding what customers share and what they don't, and making sure that one customer can neither see nor slow down another.

## Answers to clarifying questions

Give these only when asked.

| If asked about | Answer |
| --- | --- |
| Customers | 5,000 companies, called tenants. Most have fewer than 50 users |
| Traffic | 10,000 requests a second at peak. The largest tenant makes 20% of it |
| Data | 10 TB in all. The largest tenant has 1 TB |
| Large customers | About 50 pay much more. Some contracts require a separate database, or data kept in the EU |
| Seeing another tenant's data | The worst thing that can happen. It could end the company |
| Signing up | Automatic, and ready within minutes |
| Customizing | Settings and custom fields, but one version of the code for everyone |
| Releases | Several a week |
| Availability | 99.95% |
| Cost | Finance wants to know what each tenant costs us |
| Team | 40 engineers |

## Hints

Start with the first and stop as soon as the candidate moves.

| Stuck on | Hints |
| --- | --- |
| Where to start | "Should each customer have their own database? What does that look like at 5,000?" |
| Isolation | "An engineer forgets one WHERE clause. What happens?" |
| Noisy neighbors | "The largest tenant imports five years of invoices on Monday morning." |
| Failures | "A bad release goes out. How many customers notice?" |

## Deep dives

If the candidate doesn't choose, ask about these in order.

1. What is shared, and what is separate?
2. What stops one tenant from seeing another's data, even when there is a bug?
3. What stops one tenant from slowing down the rest?

## Twist

Give this at about 25 minutes.

> A customer opened an exported file and found another company's invoice in it. While you are investigating, your largest customer, with 1 TB of data, says that they need their data moved to the EU this quarter to renew their contract.

## Follow-ups by role

**Senior engineer**

- How does the database know which tenant a query is for? What happens with a connection pool?
- Where else could tenants mix, apart from the database?
- How do you change the schema for all tenants without downtime?

**Tech lead or staff engineer**

- How do 40 engineers write safe code without thinking about tenants every day?
- When does a tenant move from shared to dedicated? Who decides?
- How big should a group of tenants be?

**Engineering manager**

- Sales has promised a customer their own custom version. What do you do?
- An auditor asks you to prove that tenants are separate. What do you show?
- Dedicated customers take up half of your team's time. What changes?

## What separates the scores

- **2:** Picks one model for every tenant, or relies only on developers adding a tenant filter.
- **3:** Mixes shared and dedicated by need, enforces separation in the database as well as the code, and limits each tenant.
- **4:** Splits tenants into cells to contain failures. Covers the places people forget: caches, queues, files, logs and background jobs.
