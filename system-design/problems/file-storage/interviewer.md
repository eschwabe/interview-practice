# File storage and sync: interviewer notes

> **Spoilers.** Don't read this if you plan to practice the problem.

**What it tests:** moving large files reliably, and keeping many devices in step when any of them can be offline or edit the same file.

## Answers to clarifying questions

Give these only when asked.

| If asked about | Answer |
| --- | --- |
| Users | 50 million, of whom 10 million are active each day |
| Storage | 10 GB per user on average, in files averaging 2 MB |
| Uploads | 100 million files a day |
| Largest file | 50 GB |
| Sync speed | Other online devices see a change within 10 seconds |
| Connected devices | About 5 million at once |
| Offline | People can edit offline and sync later |
| Conflicts | Never lose anyone's work. Keeping both copies is fine |
| Sharing | A folder can be shared with other people, who can edit it |
| History | Deleted files and old versions can be restored for 30 days |
| Editing together | Not needed. This isn't Google Docs |
| Durability | Losing a file is the worst thing we can do |
| Regions | One Region |

## Hints

Start with the first and stop as soon as the candidate moves.

| Stuck on | Hints |
| --- | --- |
| Large uploads | "The connection drops at 49 of 50 GB. What happens?" Then: "Do the bytes need to go through your servers?" |
| Small edits | "I change one line in a 1 GB file. What gets uploaded?" |
| Finding changes | "My laptop was off for a day. How does it know what it missed?" |
| Conflicts | "How does the server know that my edit was based on an old version?" |

## Deep dives

If the candidate doesn't choose, ask about these in order.

1. How does a large file get uploaded, and what makes it resumable?
2. How does a device find out what changed?
3. What happens when two devices edit the same file offline?

## Twist

Give this at about 25 minutes.

> A company with 5,000 people shares one folder. Someone renames a top-level folder that holds 100,000 files. A minute later, a laptop that has been offline for 60 days comes back online.

## Follow-ups by role

**Senior engineer**

- How do you know that an uploaded block arrived intact?
- When is it safe to delete a block from storage?
- What stops someone with an upload link from uploading something else?

**Tech lead or staff engineer**

- Which decisions here are the hardest to change once users have data?
- How do you change the sync protocol when old clients stay installed for years?
- Where would you split this between teams?

**Engineering manager**

- A customer says that a file has disappeared. What happens in the next hour?
- What do you need to see before you let real users trust this with their files?
- Storage costs are growing faster than revenue. What do you look at first?

## What separates the scores

- **2:** Stores files in object storage and metadata in a database, but sends bytes through its own servers, or has devices list everything to find changes.
- **3:** Uploads in blocks straight to storage, gives devices a cursor into a list of changes, and detects conflicts by version.
- **4:** Orders the steps so that a crash never leaves metadata pointing at missing data. Treats the notification as a hint and the change list as the truth. Knows what a very old device must do.
