---
name: 0009 Central Server Storage
description: The central server merges an account's records per save, and the store orders those saves, fails on every unreadable answer and writes nothing that is already stored.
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

A network needs one place for progress. Several servers can write the same account.

## Decision

- `common/.../central/CentralAchievementStore` calls `GET` and `PUT /api/mcachievement/accounts/{type}/{uuid}/progress` through the MCLibs `CentralHttpClient`. `AchievementStorage.openCentral` builds it.
- The server merges a `PUT`: records that are not named stay, and the higher tier and the earliest unlock win. No server can delete an unlock of another one.
- Saves of one account are sent one after another.
- A read that fails, 404 included, fails its future. Read as an empty list, an old unlock would count as a new one. An unknown account is an empty list with status 200.
- `AchievementCache#flush` writes only what the store has not confirmed.
- An empty token, a URL that is not `https` (`http` is allowed to this machine) or a timeout below one second stops the plugin at start.

## Consequences

- It needs a central server that merges.
- Two servers that award one account the same achievement before either has read the other's both answer it as new: [[known-issues#^award-answered-twice]].
