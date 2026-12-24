---
name: Known Issues
description: Known bugs, limitations, and technical debt currently present in the repository.
tags:
  - agents/state
updated: 2026-12-24
---

# Known Issues

## Pending writes are not awaited at shutdown ^shutdown-writes

- **Where:** `MCAchievementPlugin#onDisable`, `SqlAchievementStore#close`, `CentralAchievementStore#close`
- **Symptom:** The store closes behind its queued writes on daemon threads and nothing waits for it, so an award made just before the server process ends can be lost.
- **Workaround:** None. Waiting would block a game thread, which [[0002-never-block-the-game-thread]] forbids.
- **Evidence:** the two methods above.

## Two servers can overwrite each other's award ^central-overwrite

- **Where:** `AchievementCache`, `CentralAchievementStore#saveProgress`
- **Symptom:** With `database.type: central` a save replaces every record of the account. Two servers that hold the same account in memory, such as a clan or a player whose last save failed on the server they left, can drop each other's newest award.
- **Workaround:** Award an own account on one server and call `unload` after it. Players are loaded again on each server.
- **Evidence:** [[0009-central-server-storage]]

## No tests in api and bukkit ^limited-test-coverage

- **Where:** `api/`, `bukkit/`
- **Symptom:** A change there is verified by compilation and `ArchitectureBoundaryTest`.
- **Workaround:** See [Build and Test mcachievement](../skills/build-and-test/SKILL.md).
- **Evidence:** [[repository-rules#Verifying a change]]
