# Ticket booking: interviewer notes

> **Spoilers.** Don't read this if you plan to practice the problem.

**What it tests:** never selling a seat twice, and surviving a crowd that is far larger than the number of seats.

## Answers to clarifying questions

Give these only when asked.

| If asked about | Answer |
| --- | --- |
| Normal load | 50,000 events on sale, 500,000 tickets sold a day |
| Largest sale | 60,000 seats, with 2 million people arriving in the first minute |
| Seats | People pick exact seats on a map, up to six per order |
| Holding seats | Chosen seats are held for 10 minutes while the person pays |
| Selling twice | Must never happen |
| The seat map | May be a few seconds out of date |
| Fairness | Being early shouldn't depend on having a fast connection. Bots are a real problem |
| Payment | An outside provider, usually 2 seconds, sometimes much longer |
| Paid but no seat | Must be refunded automatically, and should be very rare |
| Search | Assume that finding events is handled elsewhere |
| Regions | One Region |

## Hints

Start with the first and stop as soon as the candidate moves.

| Stuck on | Hints |
| --- | --- |
| Selling twice | "Two people click seat A12 at the same moment. Walk me through both requests." |
| Holds | "Someone closes their laptop halfway through paying. When does the seat come back?" |
| The crowd | "Two million people, 60,000 seats. How many of them should reach your database?" |
| Payment | "The provider charged the card, but you never got the answer." |

## Deep dives

If the candidate doesn't choose, ask about these in order.

1. How is a seat held, and how does the hold end?
2. What happens between payment and the ticket, when something fails?
3. How do you handle two million people?

## Twist

Give this at about 25 minutes.

> It is five minutes into the big sale. The payment provider now takes three minutes to answer. And we can see that bots hold about 30% of the seats and never pay, so real fans see a sold-out map.

## Follow-ups by role

**Senior engineer**

- Write the statement that holds three seats. What if one is already taken?
- How do you avoid deadlocks when two people pick overlapping seats?
- How do you test that a seat can't be sold twice?

**Tech lead or staff engineer**

- Would you use the same path for normal events and the largest sales?
- Which parts would you load-test before a big sale, and how?
- Partners want to sell our seats through their own sites. What changes?

**Engineering manager**

- A famous artist's sale is in six weeks. What do you do now, and what do you refuse to change?
- The sale fails in public. What do you say, to whom, in the first hour?
- Marketing wants the waiting room removed because it looks bad. How do you answer?

## What separates the scores

- **2:** Knows about locking, but holds a database lock while the person pays, or lets the whole crowd reach the seat database.
- **3:** Holds seats with one conditional update that expires, makes payment safe to retry, and puts a waiting room in front.
- **4:** Handles a payment that arrives after the hold ends. Designs a fair queue that doesn't itself become the bottleneck.
