# Roles

The same problem is used for senior engineers, tech leads and managers. What counts as a strong answer changes. Titles and expectations vary by company, so ask the recruiter what the round covers.

| | Senior engineer | Tech lead or staff engineer | Engineering manager |
| --- | --- | --- | --- |
| Who leads | You lead; the interviewer may steer the deep dives | You lead nearly all of it | You lead the scope and decisions |
| Depth | About two areas, with specifics | Several areas, including ones the interviewer didn't raise | Enough to test a design and find its weak point |
| Trade-offs | Compares options and picks one | Also weighs the cost of changing later | Also weighs people, time and business risk |
| Operations | Failure modes and what to monitor | Migration, rollout and shared standards | Staffing, on-call, sequencing and cost |

This draws on [Hello Interview's expectations by level](https://www.hellointerview.com/blog/the-system-design-interview-what-is-expected-at-each-level) and [techinterview.org's guide for managers](https://www.techinterview.org/post/3233474998/em-tech-leadership-system-design-architecture/).

## Senior engineer

Show that you can own a system from end to end. Find the hard part early, without being led to it, and support your choices with details from systems you have worked on.

**Practice:** in each deep dive, name one configuration choice and why it matters, such as a partition key or a timeout.

## Tech lead or staff engineer

Show that you can set a direction that several teams can follow. Beyond the design itself, cover:

- **Boundaries:** which team owns each part, and what contract sits between them?
- **Sequence:** what ships first, and what does it prove?
- **Migration:** how do you get there from an existing system without stopping work?
- **Restraint:** what are you choosing not to build, and when would you reconsider?

**Practice:** finish each problem with a three-step delivery plan and the one decision that would be most expensive to reverse.

## Engineering manager

Show that you could review this design, challenge it and get it delivered. You still draw the system, but judgment counts for more than internals.

- **Scope:** what is the smallest version worth launching, and how will you know it worked?
- **Challenge:** which part is more complicated than it needs to be?
- **People:** how many engineers does it take, with which skills, and what can be done in parallel?
- **Risk:** what could delay it, and what do you check first?
- **Running it:** who is on call, and is the alert load reasonable?

**Practice:** after the design, spend five minutes explaining it to an executive who asks for it in half the time.
