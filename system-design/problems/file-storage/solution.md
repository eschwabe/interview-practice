# File storage and sync: solution

> **Spoilers.** Try the problem first. This is one good answer, not the only one.

## Requirements

**Features:** upload and download files up to 50 GB; sync changes to other devices; share folders; restore files for 30 days.

**Left out:** editing together, search, previews.

**Targets**

- No accepted file is ever lost.
- Online devices see a change within 10 seconds.
- An interrupted upload resumes where it stopped.
- Conflicting edits are both kept.

## Estimates that matter

| Number | Result | What it decides |
| --- | --- | --- |
| 50 million × 10 GB | 500 PB | Object storage, and it will be the largest cost |
| 100 million files a day × 2 MB | 200 TB a day, about 2.3 GB a second | Bytes should skip our servers |
| 5,000 files each × 50 million users × 500 bytes | 125 TB of metadata, 250 billion files | Too much for one database writer to manage comfortably; partition it |
| 5 million connections that last at most 2 hours | About 700 reconnections a second | Above API Gateway's default of 500, so ask for more or run our own |

## Entities and API

- A **namespace** is one user's private space or one shared folder. It is the unit of sharing, ordering and partitioning.
- A **file** has an ID, parent folder ID, name and current version.
- A **version** has a list of block hashes.
- A **journal** is each namespace's ordered list of changes.

```
POST /v1/ns/{ns}/commits   {file_id, parent_id, name, base_version, blocks: [hash...]}
        -> 200 {version}
        -> 409 {conflict}
        -> 422 {missing: [hash...], upload_urls: [...]}
GET  /v1/ns/{ns}/changes?cursor=       -> changes, next cursor
POST /v1/ns/{ns}/blocks/download-urls  {hashes}
```

## High-level design

```mermaid
flowchart LR
    client[Desktop or<br/>mobile client] -->|commits, changes| api[Metadata service<br/>ECS]
    client <-->|blocks, by<br/>presigned URL| s3[(S3<br/>blocks)]
    api -->|check version,<br/>commit| meta[(DynamoDB<br/>files, versions, journal)]
    api -->|confirm new blocks| s3
    meta -->|stream| fan[Notifier<br/>Lambda]
    fan --> ws[WebSocket gateway]
    ws -->|something changed| client
    clean[Cleanup job] --> meta
    clean --> s3
```

**Upload.** The client splits the file into 4 MiB blocks, hashes each one and sends the list. The service answers with the blocks it doesn't have. The client uploads those straight to S3 and commits again. The service confirms with S3 that the new blocks arrived and records them. Only then does the new version exist.

**Sync.** The commit adds an entry to the namespace's journal. The notifier tells connected devices that something changed. Each device asks for changes after its cursor, then downloads only the blocks it lacks.

## Deep dives

### 1. Large uploads

| Option | For | Against |
| --- | --- | --- |
| Through our servers | Simple to control | We pay for and scale 2.3 GB a second of traffic that we only pass along |
| S3 multipart upload of the whole file | Resumable, nothing to build | A one-line edit uploads the whole file again |
| Our own blocks, each an S3 object | Resumable, uploads only what changed | More objects, more metadata, and cleanup |

**Choice: our own blocks.** Edits to existing files are the point of a sync product. For a backup tool that writes files once, multipart upload would be the better answer. [Dropbox uses blocks of up to 4 MiB](https://dropbox.tech/infrastructure/-broccoli--syncing-faster-by-syncing-less).

**Order matters.** Blocks first, then metadata. If the client crashes in between, some unused blocks are left over, which cleanup removes. The other order would show other devices a file whose contents don't exist.

**Integrity.** The block's name is its SHA-256 hash, and the upload URL requires a matching checksum, so S3 rejects damaged or different content.

**Upload URLs** work for [anyone who holds them until they expire](https://docs.aws.amazon.com/AmazonS3/latest/userguide/using-presigned-url.html). Make them last 15 minutes, and allow one block each.

**A 50 GB file has about 12,000 blocks.** At 32 bytes a hash that is about 380 KB, just under DynamoDB's 400 KB item limit. That is too close, so store long block lists in S3 and keep a pointer.

**Fixed blocks have a weakness:** inserting one byte at the start shifts every block after it. Choosing boundaries from the content fixes that and costs more processing on the device. Start with fixed blocks, which handle appends and in-place changes well.

**Share blocks between users?** Storing identical blocks once saves space. But if the service says "I already have that block", anyone can test whether somebody has a certain file, or claim one by knowing its hash. Share blocks only within a namespace.

### 2. Finding out what changed

| Option | For | Against |
| --- | --- | --- |
| Compare full listings | No server state | Thousands of files per check |
| Send each change over the socket | Fast | A missed message means a device is wrong forever |
| Journal with a cursor, plus a hint | Correct after any gap | Needs an ordered journal |

**Choice: journal and hint.** The socket says only "namespace 42 changed". The device then reads from its cursor. Losing a hint costs time, not correctness, because devices also check every few minutes, at a random offset.

A commit is one DynamoDB transaction: check that the file is still at `base_version`, write the new version, advance the namespace's sequence number and add the journal entry. Partitioning by namespace keeps all of that together. The sequence number makes commits in one namespace take turns, which suits people editing files and wouldn't suit a machine writing thousands of files a second.

### 3. Conflicts

Every commit names the version it started from. If the file has moved on, the service returns `409`.

The device then saves its copy as a new file, "report (Sam's conflicted copy)", and downloads the current version. Both survive, and a person decides. The service can't merge formats it doesn't understand, and letting the last write win would silently lose work.

### 4. Deleting safely

Deleting marks the file and keeps its versions for 30 days. After that, a cleanup job looks for blocks that no version in the namespace uses.

The danger is a new commit that reuses a block just as cleanup removes it. So cleanup only marks the block at first, commits treat a marked block as missing, and removal happens days later. S3 versioning gives one more chance to recover from a bug.

This job can destroy user data, so it deserves the most careful testing, a daily limit on how much it may delete, and an alarm when it nears that limit.

## Operations

| If this fails | Users see | Response |
| --- | --- | --- |
| Notifier or sockets | Sync slows to a few minutes | Devices keep checking on their own |
| Metadata service | No syncing; local files still work | Clients queue changes and retry with jitter |
| S3 slows requests during a surge | Slower uploads | Clients back off. Block names start with a random namespace ID, which spreads load |

**Monitoring:** time from commit to other devices; commit error rate; conflicts per thousand commits, since a jump suggests a client bug; and a job that keeps checking a sample of files for missing or damaged blocks.

**Cost:** storage dominates. Move blocks that nobody reads to cheaper S3 classes, and check how much is old versions. Many files are far smaller than 4 MiB, so request charges matter too.

**Rollout:** clients can't be rolled back once installed. Release to a small share first, put a version in the protocol, and let the server turn features off.

## AWS choices

| Need | Choice | Why | Consider instead when |
| --- | --- | --- | --- |
| Blocks | S3 | Durable, cheap, direct access for clients | |
| Metadata and journal | DynamoDB, partitioned by namespace | Size, transactions, change stream | Aurora, at a smaller scale or with richer queries |
| Hints to devices | API Gateway WebSocket | No servers to run | Own gateway on ECS, for connections over 2 hours or lower cost at this size |
| Popular shared downloads | CloudFront with signed URLs | Fewer reads from S3 | |

## Answer to the twist

**Renaming a folder of 100,000 files.** Each file stores its parent's ID, not its full path. So the rename changes one record and adds one journal entry. If paths were stored in every file, it would be 100,000 writes and as many journal entries for each of 5,000 people.

All 5,000 people's devices then ask for changes at about the same time. Spread the hints over a few seconds, still inside the 10-second target, and cache the latest journal entries in the service. No blocks move, because the contents are the same.

Moving the folder to a different namespace would be harder, because each file really does change owner. Do that as a background job.

**The laptop after 60 days.** The journal goes back only 30 days, so its cursor is too old. The server says so, and the device compares a full listing with its own records:

| On the laptop | On the server | Do |
| --- | --- | --- |
| Unchanged since last sync | Deleted | Delete it locally |
| Unchanged since last sync | Newer version | Download |
| Edited offline | Same version as before | Upload |
| Edited offline | Changed or deleted | Keep both, or restore as a conflicted copy |
| New | Not there | Upload |

The device needs to remember the version it last synced for each file. Without that, it can't tell "deleted while I was away" from "created here", and it would bring back everything that others had deleted.

## Role notes

**Tech lead.** Hardest to change later: the block size and hash, the namespace as the unit of ordering, and the sync protocol. Spend design time there. Split teams at the commit API: one owns clients, another owns metadata and storage.

**Manager.** Don't launch until restoring files has been tested and the consistency checker has run clean on real employee data for weeks. For the missing file, the journal shows who changed what and from which device. Restore first, then investigate. If cost grows, look at old versions, inactive accounts and storage classes before touching the design.

## Common mistakes

- Sending file contents through the application servers.
- Trusting the push message instead of a journal.
- Saving metadata before the blocks are stored.
- Storing full paths, which makes a rename expensive.
- Treating "delete" as simple.

## Further reading

- [Dropbox: syncing faster by syncing less](https://dropbox.tech/infrastructure/-broccoli--syncing-faster-by-syncing-less)
- [S3: presigned URLs](https://docs.aws.amazon.com/AmazonS3/latest/userguide/using-presigned-url.html)
- [S3: multipart upload limits](https://docs.aws.amazon.com/AmazonS3/latest/userguide/qfacts.html)
- [DynamoDB: item and transaction limits](https://docs.aws.amazon.com/amazondynamodb/latest/developerguide/Constraints.html)
