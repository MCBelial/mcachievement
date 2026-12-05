---
name: 2026-11-15 Shared Accounts
description: Task record for MCAchievement 0.5.0, every account with progress registered in the shared accounts table, and the MCMultiverse and MCRealm soft depends.
tags:
  - agents/history
  - area/common
date: 2026-11-15
---

# 2026-11-15 Shared Accounts

**Status:** done, merged through release 0.5.0

## Goal

MCMultiverse and MCRealm keep a shared `accounts` table that every plugin keyed by
`account_type` + `account_uuid` can register its accounts in. MCAchievement creates the
same table with the same statement, registers an account before it writes progress for it,
and points `mcachievement_progress` at it. Every `plugin.yml` soft depends on MCMultiverse
and MCRealm, so when either is installed it loads first and creates the table.

## Objective

* `accounts` is created with the shared SQLite statement, byte for byte; a unit test pins
  its SHA-256. SQLite is the only SQL backend MCAchievement has.
* An account is inserted into `accounts` if missing before progress is saved for it.
* `mcachievement_progress` uses the shared column types (`TEXT`) for `account_type` and
  `account_uuid`, with a composite foreign key to `accounts`.
* `account_property` is not created; the memory backend is untouched.
* `softdepend: [MCAgents, MCMultiverse, MCRealm]` on every platform.
* The build passes; the chain merges in order and Publish and Release are green.

## Decisions taken while the owner was away

| Question | Choice |
|---|---|
| Version | `0.5.0`: the schema changes, the API does not. |
| The 0.1.0 in-place migration | Removed. The new table carries a foreign key the old rows could not satisfy, and nothing is in production. |
| `ON DELETE` on the foreign key | None (the default restrict): deleting an account must not delete progress. |
| Register an account when the saved set is empty | No. An empty save only deletes rows, so it references no account. |

## Tasks

| # | Title | Branch | PR |
|---|---|---|---|
| 1 | Task record | `plan/shared-accounts` | #26 |
| 2 | Shared accounts table | `feat/shared-accounts` | #27 |
| 3 | Soft depend on MCMultiverse and MCRealm | `chore/softdepend-universe` | #28 |
| 4 | Release | `release/0.5.0` | #29 |

## Progress

### Task 1 — plan/shared-accounts

* Added this record and its memory index row.
* Next: task 2 creates the shared table.

### Task 2 — feat/shared-accounts

* `schema/accounts/sqlite.sql` holds the shared statement byte for byte;
  `SharedAccountsChecksumTest` pins its SHA-256.
* `ProgressSchema` creates `accounts` and `mcachievement_progress` with `TEXT` account
  columns and the foreign key; the 0.1.0 migration and its test are gone.
* `SqlAchievementStore` inserts the account before a non-empty save, and
  `AchievementStorage` opens SQLite connections with `foreign_keys` on.
* Docs: `wiki/information/accounts-and-storage.md`, project wiki index.
* Local run: the build passes, 16 tests.
* Next: task 3 adds the soft depends.

### Task 3 — chore/softdepend-universe

* Every `plugin.yml` soft depends on MCAgents, MCMultiverse and MCRealm.
* Next: task 4 cuts 0.5.0.

### Task 4 — release/0.5.0

* Set `project-version=0.5.0` and added `wiki/logs/0/5/0/CHANGELOG.md`, listed in the logs
  index.
* The chain merges in order #26 to #29; merging #29 runs Publish, then Release.
