# Metrics monitoring and alerting: interviewer notes

> **Spoilers.** Don't read this if you plan to practice the problem.

**What it tests:** taking in a constant, heavy flow of small writes, and keeping alerts working when everything else is failing.

## Answers to clarifying questions

Give these only when asked.

| If asked about | Answer |
| --- | --- |
| What sends metrics | 20,000 hosts and containers, about 500 metrics each |
| How often | Every 15 seconds |
| Kinds of data | Numbers over time, such as CPU, request counts and latency. Logs and traces are out of scope |
| Users | 100 teams, 5,000 alert rules, about 1,000 dashboards |
| Dashboards | Load in under 2 seconds for the last few hours |
| Alerts | Fire within one minute of the problem showing in the data |
| Keeping data | Full detail for 15 days, less detail for two years |
| Losing data | A few missing points are fine. A missed alert isn't |
| Late data | Usually seconds, up to 5 minutes after a network problem |
| Existing tools | We may use managed services, but explain what they do inside |
| Regions | Two Regions. Each may have its own system |

## Hints

Start with the first and stop as soon as the candidate moves.

| Stuck on | Hints |
| --- | --- |
| Volume | "How many numbers arrive each second?" Then: "How often are they read?" |
| Storage | "What do two readings from the same metric, 15 seconds apart, have in common?" |
| Slow dashboards | "Someone asks for a year of data. How many points can a screen show?" |
| Alerts | "The network fails. How does anyone find out, if the alerting system is behind it?" |

## Deep dives

If the candidate doesn't choose, ask about these in order.

1. How is the data stored so that both writing and reading are fast?
2. How do alerts work, and what happens when the data stops?
3. What stops one team from overwhelming the system?

## Twist

Give this at about 25 minutes.

> A team released a change that adds a customer ID to one of its metrics. The number of series jumped from 10 million to 200 million in ten minutes. During this, a shared database failed, and the on-call engineer received 900 pages.

## Follow-ups by role

**Senior engineer**

- Would the servers push metrics, or would you collect them? Why?
- How do you calculate a 99th percentile across 200 servers?
- An alert rule reads the last five minutes, and data arrives two minutes late. What happens?

**Tech lead or staff engineer**

- Would you build this, run open source, or buy it?
- How do you get 100 teams to name metrics the same way?
- Who may create an alert that wakes someone up?

**Engineering manager**

- Monitoring costs have reached 15% of the cloud bill. What do you do?
- How do you know whether alerts are any good?
- An outage lasted an hour before anyone noticed. What do you ask afterwards?

## What separates the scores

- **2:** Has a pipeline into a time-series database, but can't say why it suits the data. Alerts share every dependency with the system they watch.
- **3:** Explains series, compression and rollups with numbers, sets limits by team, and alerts when data goes missing.
- **4:** Has something outside the system watching it. Alerts on what users experience and groups related alerts.
