# Framework

A 45-minute interview in five stages. The times are a guide: spend longer where the problem is hard, but always leave time for the deep dives.

| Stage | Minutes | You finish with |
| --- | --- | --- |
| 1. Requirements | 5 | Top three features and three to five measurable quality targets |
| 2. Entities and API | 7 | The main data objects, and the endpoints or events |
| 3. High-level design | 15 | A diagram that satisfies every endpoint |
| 4. Deep dives | 13 | The two hardest parts solved, with alternatives compared |
| 5. Operations | 5 | Failure modes, monitoring, cost and rollout |

For a 60-minute interview, add the time to stages 3 and 4.

The first four stages follow [Hello Interview's delivery framework](https://www.hellointerview.com/learn/system-design/in-a-hurry/delivery). The fifth is added here because infrastructure, lead and manager interviews often go there.

## 1. Requirements

Ask who uses the system and what they need to do. Agree on about three features and say what you are leaving out.

Then set quality targets with numbers: "redirects finish within 100 ms at the 99th percentile", not "low latency". Consider scale, latency, availability, consistency, durability and security, and keep only the ones that shape this design.

Do arithmetic only when the result would change a decision. Say which decision before you start.

*Common mistakes:* listing ten features, accepting a vague target, estimating storage and then never using the number.

## 2. Entities and API

Name the main objects, then write the endpoints or events that satisfy each feature. Take the user's identity from the authentication token, not from the request body.

*Common mistakes:* designing every column of the schema, forgetting pagination, or leaving out what happens when a client retries a write.

## 3. High-level design

Build the diagram one endpoint at a time, following a request from the client to the data store and back. Get something simple that works before you make it scale. When you see a problem to solve later, say so and move on.

Name the kind of component first and the product second: "a durable queue, SQS here, because we need retries and no ordering". The reason matters more than the name, and it still makes sense to an interviewer who doesn't use AWS.

*Common mistakes:* starting with a cache, a queue and ten services before one request works; drawing boxes that no requirement needs.

## 4. Deep dives

Pick the two parts most likely to break a quality target, and say why you picked them. For each one:

1. State the problem, with a number if you have one.
2. Offer two or three options.
3. Choose one and say what you give up.
4. Say what would make you change your mind.

*Common mistakes:* waiting to be asked, going deep on the part you know instead of the part that is hard, presenting one option as the only one.

## 5. Operations

Cover these briefly, starting with whichever matters most here:

- **Failure:** what happens when each dependency is slow or down?
- **Monitoring:** which two or three measurements tell you that users are affected?
- **Cost:** what is the largest cost, and what would reduce it?
- **Rollout:** how does this ship safely, and how do you undo it?

*Common mistakes:* running out of time, or saying "add monitoring" without saying what to measure.

## Throughout

- Say what you are doing and why, then pause so the interviewer can redirect you.
- Treat hints as directions. Interviewers rarely give one by accident.
- When you don't know something, say so, make an assumption and continue.
