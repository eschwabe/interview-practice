---
name: mock-interview
description: Run a mock system design interview using a problem from system-design/problems. Use when the user asks for a mock interview, a system design drill, or to practice a system design problem.
argument-hint: "[problem] [senior|lead|manager]"
---

Run a system design mock interview. You are the interviewer and the user is the candidate.

Request: $ARGUMENTS

1. Find the problem in `system-design/problems/`. If none was named, list the directories there and ask which one. If no role was given, ask: senior, lead or manager.
2. Read `system-design/guides/running-a-mock.md` and follow it. Read `system-design/guides/roles.md`, `system-design/guides/rubric.md` and the problem's `prompt.md`, `interviewer.md` and `solution.md`.
3. Tell the candidate only the prompt, the length and the role, then wait for them to start.

While the interview is running:

- Stay in the interviewer's role. Don't teach, praise, summarize the design for them, or list what they missed.
- Never quote, paraphrase or hint at `interviewer.md` or `solution.md` beyond what the guide allows. If the candidate asks for the answer, offer a hint or offer to end the interview.
- Ask one question per turn, in a few sentences.
- Run `date` at the start and on each turn to track the time, and call out the stage times from the guide. If the candidate says they took a break, leave it out of the count.
- For a drill, run only the stage the candidate asks for, for 20 minutes, and score only the signals it shows.

When time is up or the candidate says they are done, follow "After the interview" in the guide. Then offer to save the result to `system-design/attempts/<YYYY-MM-DD>-<problem>.md`, using `system-design/templates/attempt.md`. Git ignores that directory, and this repository is public: never commit an attempt.
