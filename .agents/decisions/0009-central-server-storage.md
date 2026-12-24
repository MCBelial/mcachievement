---
name: 0009 Central Server Storage
description: The central store replaces an account's records per save, orders those saves, fails on every unreadable answer and writes nothing that is already stored.
tags:
  - agents/decision
date: 2026-12-24
status: accepted
related:
  - "[[async-and-threading]]"
  - "[[0002-never-block-the-game-thread]]"
---

# 0009 Central Server Storage

## Context

A network needs one place for progress. `AchievementStore#saveProgress` replaces every record of an account, and several servers can now write the same account.

## Decision

- `common/.../central/CentralAchievementStore` calls `GET` and `PUT /api/mcachievement/accounts/{type}/{uuid}/progress` through the MCLibs `CentralHttpClient`. `AchievementStorage.openCentral` builds it.
- Saves of one account are sent one after another, because two requests at once could arrive in the wrong order.
- A read that fails, 404 included, fails its future. Read as an empty list, the next award would erase the stored progress. An unknown account is an empty list with status 200.
- `AchievementCache#flush` writes only what the store has not confirmed. A quit on one server would otherwise overwrite an award made on the next one.
- An empty token, a URL that is not HTTP or a timeout below one second stops the plugin at start.

## Consequences

- It needs a central server of version 1.0.0 or newer.
- Two servers that hold one account can still overwrite each other: [[known-issues#^central-overwrite]].
