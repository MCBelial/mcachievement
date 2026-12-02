---
name: Memory Index
description: Index of the MCAchievement task records and live state that carry work across sessions.
---

# Memory Index

**Scope:** `.agents/memory/`
**Parent:** [`root-index.md`](root-index.md)

## State

| File | Purpose |
|---|---|
| [`state/repository-state.md`](../memory/state/repository-state.md) | Live state, what is built, what is not, and the next obvious step. |

## Tasks

| File | Purpose |
|---|---|
| [`tasks/gradle-scaffold.md`](../memory/tasks/gradle-scaffold.md) | Task record for the instruction set and the six-module Gradle build. |
| [`tasks/modernize-plugin.md`](../memory/tasks/modernize-plugin.md) | Task record for the MCAgents layout, shared Gradle plugin and CI, MCAgents tools, and MCIdentity accounts. |
| [`tasks/tool-permissions.md`](../memory/tasks/tool-permissions.md) | Record of giving every AI tool a permission node for MCAgents to filter by; closes with release 0.3.0. |
| [`tasks/disabled-default.md`](../memory/tasks/disabled-default.md) | Record of adding the `enable` flag, shipped `false` by default; closes with release 0.3.1. |
| [`tasks/profession-wearing.md`](../memory/tasks/profession-wearing.md) | Record of keying every player's progress to the player account after MCIdentity moved to profession wearing; closes with release 0.4.0. |
| [`tasks/shared-accounts.md`](../memory/tasks/shared-accounts.md) | Record of registering every account with progress in the shared `accounts` table and soft depending on MCMultiverse and MCRealm; closes with release 0.5.0. |
