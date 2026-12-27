# Multi-tenant SaaS platform: solution

> **Spoilers.** Try the problem first. This is one good answer, not the only one.

## Requirements

**Features:** sign up a tenant; serve its users; manage plans, limits and settings; report usage and cost by tenant.

**Left out:** the invoicing features themselves.

**Targets**

- A tenant never sees another's data, even when one layer has a bug.
- One tenant's load doesn't slow the others noticeably.
- One failure or bad release affects a small share of tenants.
- One codebase, with new tenants ready in minutes.

## Estimates that matter

| Number | Result | What it decides |
| --- | --- | --- |
| 5,000 tenants, each with its own database | 5,000 databases to patch, upgrade and pay for | Not for everyone, with 40 engineers |
| All others share 8,000 requests a second | Under 2 a second each on average | Small tenants must share, or most capacity sits idle |
| Largest tenant: 2,000 requests a second and 1 TB | As much as 1,000 small ones | It can't sit beside small tenants without limits |
| 10 groups of 500 tenants | About 1 TB each, and a failure affects 10% | Groups of a manageable size |

## Entities and API

A **tenant** has a plan, limits, settings and a home **cell**. A **user** belongs to a tenant. Every business record carries a `tenant_id`.

```
POST /admin/tenants                {name, plan, region}  -> 202, then ready
PUT  /admin/tenants/{id}/limits
POST /admin/tenants/{id}/move      {target_cell}
```

Customer requests never contain a tenant ID that the service trusts. It comes from the signed login token.

## High-level design

```mermaid
flowchart LR
    user[Tenant's users] --> router[Router<br/>tenant to cell]
    router --> c1
    router --> c2
    router --> c3
    subgraph c1[Shared cell 1: 500 tenants]
        a1[App on ECS] --> d1[(Aurora)]
    end
    subgraph c2[Shared cell 2: 500 tenants]
        a2[App on ECS] --> d2[(Aurora)]
    end
    subgraph c3[Dedicated cell, EU: 1 tenant]
        a3[App on ECS] --> d3[(Aurora)]
    end
    control[Control plane<br/>sign-up, plans, releases, usage] -.-> router
    control -.-> c1
    control -.-> c2
    control -.-> c3
```

The platform has two parts:

- **The control plane** is small and knows about all tenants: sign-up, plans, which cell each tenant lives in, releases and usage.
- **Cells** run the product. Each is a complete copy with its own compute, database, cache and queues. Cells never talk to each other.

A dedicated customer is simply a cell with one tenant. It runs the same code and gets the same releases.

## Deep dives

### 1. What to share

| Model | For | Against |
| --- | --- | --- |
| Everything separate (silo) | Strongest separation, easy to explain | Costly, slow to operate at 5,000 |
| Everything shared (pool) | Cheapest, one thing to run | Separation depends on code; tenants compete |
| Shared, with exceptions | Pay for separation only where it matters | Two setups to support |

**Choice: shared cells by default, dedicated cells for those who need them.** [AWS's SaaS guidance](https://docs.aws.amazon.com/wellarchitected/latest/saas-lens/targeted-isolation.html) also treats this as a choice for each part of a system, not for all of it.

**Why cells?** If all 5,000 tenants shared one database, one bad migration would stop every customer. With ten cells it stops 10%. Releases go to one cell at a time, which limits a bad one too. This is a [cell-based architecture](https://docs.aws.amazon.com/wellarchitected/latest/reducing-scope-of-impact-with-cell-based-architecture/reducing-scope-of-impact-with-cell-based-architecture.html). The cost is spare capacity in every cell, and tools to manage them all.

The router is the one part that everyone shares, so keep it tiny: a cached lookup from tenant to cell that continues with its last known copy if the control plane is down.

### 2. Keeping data apart

Assume that someone will forget a filter. Use layers, so that one mistake isn't enough:

1. **Identity.** The tenant comes from the signed token and is fixed when the request starts.
2. **Code.** A shared data library adds the tenant to every query. Developers don't write it by hand.
3. **Database.** PostgreSQL row-level security makes other tenants' rows invisible, whatever the query says.

```sql
ALTER TABLE invoices ENABLE ROW LEVEL SECURITY;
ALTER TABLE invoices FORCE ROW LEVEL SECURITY;
CREATE POLICY tenant_only ON invoices
  USING (tenant_id = current_setting('app.current_tenant')::uuid);

-- At the start of each transaction:
SELECT set_config('app.current_tenant', $1, true);
```

Three details decide whether this works:

- **Set the tenant for the transaction, not the session.** That is what `true` does above. Connections are reused, and a session setting would leak into the next request.
- **Don't connect as the owner of the tables.** Owners skip these policies unless they are forced, and superusers always do.
- **Fail closed.** If no tenant is set, the query returns an error, not every row.

**Elsewhere,** the same mistake can happen in quieter places:

| Place | Protection |
| --- | --- |
| Cache | Tenant ID at the start of every key, added by the library |
| Files in S3 | A folder for each tenant, with temporary credentials limited to that folder |
| Queues and jobs | Tenant ID in every message. A worker sets it before doing anything |
| Search and reports | A tenant filter added on the server |
| Logs | Tenant ID on every line, and no customer content |

**Test it all the time.** An automated test signs in as tenant A and requests tenant B's records from every endpoint. A new endpoint without this test fails the build.

### 3. Noisy neighbors

- **Limits by plan** at the entrance to each cell, with a clear message when they are reached.
- **Background work** such as imports goes through a queue. [SQS fair queues](https://docs.aws.amazon.com/AWSSimpleQueueService/latest/SQSDeveloperGuide/sqs-fair-queues.html) keep one tenant's backlog from delaying others, using the tenant ID as the message group.
- **Database:** time limits on queries, a cap on connections for each tenant, and indexes that begin with `tenant_id`.
- **Move the tenant.** If one keeps outgrowing its neighbors, give it a quieter cell or its own.

## Operations

**Monitoring:** every measure by tenant and by cell. Averages hide the one customer whose requests all fail.

**Cost by tenant:** record usage, meaning requests, storage and job time, and divide each cell's bill accordingly. It will be approximate, and good enough to show which tenants lose money.

**Schema changes:** in small steps that work with both the old and the new code: add, fill in, switch, remove. One cell at a time.

**Releases:** an internal cell first, then a small one, then the rest over a day. Dedicated cells go last, but they do go. A customer on an old version is the beginning of a second product.

## AWS choices

| Need | Choice | Why | Consider instead when |
| --- | --- | --- | --- |
| Data | Aurora PostgreSQL, one cluster per cell | Relations, transactions, row-level security | DynamoDB with the tenant in the key, for simple records |
| Compute | ECS on Fargate | Same setup in every cell | EKS, if the team already runs it |
| Separation of cells | One AWS account per cell | Separate limits, bills and permissions | Several cells per account, if there are hundreds |
| Login | Cognito, or an identity provider | Single sign-on for each tenant | |
| New cells | Infrastructure as code, run by the control plane | A dedicated cell is a routine job | |

## Answer to the twist

**The export comes first.** It is a security incident, and the contract can wait a day.

1. **Stop it.** Turn off exports for everyone, not only for that customer.
2. **Find the extent.** Which exports ran, for whom, and since which release? Check each file's records against its tenant ID. Keep the logs and files as evidence.
3. **Tell people.** Bring in Legal and Security at once. Contracts and privacy laws set deadlines for telling customers, often within days.
4. **Find the cause.** Exports run in the background, where there is no login token. A likely cause is a worker that connected as a privileged user, or kept the previous job's tenant.
5. **Fix the class of error.** Every worker sets the tenant from its message inside the transaction and connects as an ordinary user. A final check rejects any file containing another tenant's ID. Search for every other job built the same way.

**Moving to the EU.** With cells, this is a move from a shared cell to a dedicated one in an EU Region:

1. Create the cell from the same templates.
2. Copy the data while the tenant keeps working, then keep copying changes. Copying by tenant has to be built and tested, since database replication copies whole databases.
3. Rehearse with a copy, and compare counts and totals.
4. Agree on a time. Make the tenant read-only for a few minutes, copy the last changes, check, and switch the router.
5. Keep the old copy read-only for an agreed time, then delete it, including from backups when they expire.

Ask what "in the EU" covers: backups, logs, support staff's access and email providers may count too. Promise this quarter only once the export incident is closed, since both need the same people.

## Role notes

**Tech lead.** Safety comes from the default path: the library sets the tenant, the database enforces it, and the build tests it. Size cells by how many customers you accept losing at once and by what you can restore in time, not by the largest database available.

**Manager.** Turn "a custom version" into settings that any customer could use, or decline. Show the auditor the policies, the automated tests and their history. If dedicated customers take half the team's time, automate their cells, raise their price, or offer fewer variations.

## Common mistakes

- One database for each tenant, without counting them.
- Trusting a tenant ID sent by the browser.
- Protecting the web requests and forgetting background jobs.
- Setting the tenant on a pooled connection.

## Further reading

- [AWS SaaS Lens: targeted isolation](https://docs.aws.amazon.com/wellarchitected/latest/saas-lens/targeted-isolation.html)
- [AWS: row-level security recommendations](https://docs.aws.amazon.com/prescriptive-guidance/latest/saas-multitenant-managed-postgresql/rls.html)
- [AWS: cell-based architecture](https://docs.aws.amazon.com/wellarchitected/latest/reducing-scope-of-impact-with-cell-based-architecture/reducing-scope-of-impact-with-cell-based-architecture.html)
