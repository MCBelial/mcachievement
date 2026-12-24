---
name: 2026-12-24 Central Server Storage
description: Task record for keeping achievement progress on the MCEngine central server.
tags:
  - agents/history
  - area/storage
date: 2026-12-24
---

# Central Server Storage

**Status:** done on branch `feat/central-server`

## Changes

- `database.type: central` with a `central_server` block, `CentralAchievementStore` and `AchievementStorage.openCentral`, see [[0009-central-server-storage]].
- `AchievementCache#flush`, and with it `unload`, writes only what is not stored yet.
- `ArchitectureBoundaryTest` also forbids server code to name the central store.

## Verification

- `./gradlew test build` passed. `CentralAchievementStoreTest` checks paths, bodies, refused calls, the order of saves and closing against a local HTTP server.
- Not run against a real central server: the routes were still being written.
