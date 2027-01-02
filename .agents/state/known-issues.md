---
name: Known Issues
description: Known bugs, limitations, and technical debt currently present in the repository.
tags:
  - agents/state
updated: 2027-01-02
---

# Known Issues

## Two servers can both answer an award as new ^award-answered-twice

- **Where:** `AchievementCache`, `CentralAchievementStore`
- **Symptom:** With `database.type: central`, two servers that hold the same account in memory, such as a clan, can both answer the same award as new. Nothing stored is lost, but a plugin that pays a reward on that answer pays it twice.
- **Workaround:** Award an own account on one server and call `unload` after it. A player is read again on each join.
- **Evidence:** [[0009-central-server-storage]]

## Counting limits ^counting-limits

- **Where:** `TriggerListener`, `AchievementCache#hold`
- **Symptom:** A block placed and broken again counts each time. Counts of the last 30 seconds are lost on a crash. A join before MCRealm knows the realm, after 40 ticks, is not counted. A server can write back progress of an achievement another server just deleted.
- **Workaround:** None.
- **Evidence:** [[0013-definitions-in-the-storage]]

## No tests in api ^limited-test-coverage

- **Where:** `api/`, the listeners and command of `bukkit/`
- **Symptom:** A change there is verified by compilation and `ArchitectureBoundaryTest`.
- **Workaround:** See [Build and Test mcachievement](../skills/build-and-test/SKILL.md).
- **Evidence:** [[repository-rules#Verifying a change]]
