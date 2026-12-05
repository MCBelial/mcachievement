---
name: 0005 Key Progress to Player Accounts in the Shared Table
description: Progress is keyed by the player account and registered in the shared accounts table; MCIdentity is not read.
tags:
  - agents/decision
date: 2026-11-14
status: accepted
related:
  - "[[2026-11-14-profession-wearing]]"
  - "[[2026-11-15-shared-accounts]]"
---

# 0005 Key Progress to Player Accounts in the Shared Table

## Context

MCIdentity 5.0.0 moved to one character per player, and sibling plugins keep a shared `accounts` table keyed by `account_type` and `account_uuid`.

## Decision

Resolve every player to `account_type = player` with the player UUID, register the account in `accounts` before saving progress, and reference it from `mcachievement_progress` by composite foreign key. Released as 0.4.0 and 0.5.0.

## Consequences

No MCIdentity binding. A unit test pins the SHA-256 of the shared SQLite statement. Every `plugin.yml` soft depends on MCAgents, MCMultiverse and MCRealm.

## Evidence

- [[2026-11-14-profession-wearing]]
- [[2026-11-15-shared-accounts]]
