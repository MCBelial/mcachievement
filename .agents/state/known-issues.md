---
name: Known Issues
description: Known bugs, limitations, and technical debt currently present in the repository.
tags:
  - agents/state
updated: 2026-12-22
---

# Known Issues

## No LICENSE file ^no-license

- **Where:** repository root
- **Symptom:** There is no `LICENSE`. The owner has not supplied a type, holder or year, and none may be invented.
- **Workaround:** None.
- **Evidence:** [[2026-10-02-repository-state-log]]

## Pending writes are not awaited at shutdown ^shutdown-writes

- **Where:** `MCAchievementPlugin#onDisable`, `SqlAchievementStore#close`
- **Symptom:** The store closes behind its queued writes on a daemon thread and nothing waits for it, so an award made just before the server process ends can be lost.
- **Workaround:** None. Waiting would block a game thread, which [[0002-never-block-the-game-thread]] forbids.
- **Evidence:** the two methods above.

## No tests in api and bukkit ^limited-test-coverage

- **Where:** `api/`, `bukkit/`
- **Symptom:** A change there is verified by compilation and `ArchitectureBoundaryTest`.
- **Workaround:** See [Build and Test mcachievement](../skills/build-and-test/SKILL.md).
- **Evidence:** [[repository-rules#Verifying a change]]
