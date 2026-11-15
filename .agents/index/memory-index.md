---
name: memory-index
description: Index of .agents/memory/ — the task records and live state that carry work across sessions.
---

# Memory Index

**Scope:** `.agents/memory/`
**Parent:** [`root-index.md`](root-index.md)

This index owns `.agents/memory/`. Nothing outside that tree may dictate or write files
inside it. Any file added to or removed from `.agents/memory/` is reflected here in the
same commit.

Memory is always **local** — never shared, never part of the instruction set. A memory file
records what happened; an instruction file tells an agent what to do. They are different
things and neither is a substitute for the other.

This index is read at the start of **every** session, and it is the standing exception to
the routing protocol: load only the rows whose scope matches the current request, so a
session continues prior work instead of restarting it.

## State

| File | Purpose |
|---|---|
| [`state/repository-state.md`](../memory/state/repository-state.md) | Live state: the stack, what is built and what is not, and the next obvious step. |

## Tasks

| File | Purpose |
|---|---|
| [`tasks/gradle-scaffold.md`](../memory/tasks/gradle-scaffold.md) | Task record for the instruction set and the six-module Gradle build. |
| [`tasks/modernize-plugin.md`](../memory/tasks/modernize-plugin.md) | Task record for the MCAgents layout, shared Gradle plugin and CI, MCAgents tools, and MCIdentity accounts. |
| [`tasks/tool-permissions.md`](../memory/tasks/tool-permissions.md) | Record of giving every AI tool a permission node for MCAgents to filter by; closes with release 0.3.0. |
| [`tasks/disabled-default.md`](../memory/tasks/disabled-default.md) | Record of adding the `enable` flag, shipped `false` by default; closes with release 0.3.1. |
| [`tasks/profession-wearing.md`](../memory/tasks/profession-wearing.md) | Record of keying every player's progress to the player account after MCIdentity moved to profession wearing; closes with release 0.4.0. |
| [`tasks/shared-accounts.md`](../memory/tasks/shared-accounts.md) | Record of registering every account with progress in the shared `accounts` table and soft depending on MCMultiverse and MCRealm; closes with release 0.5.0. |

A task record is created as **task 1**, before the work, and each task appends its own
`### Task k — {branch}` entry in the same commit as its work — never in a follow-up
commit, and never batched at the end. `git log -p` on that one file replays the work task
by task.
