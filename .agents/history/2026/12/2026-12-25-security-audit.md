---
name: Security Audit
description: Fixes of a security audit of the progress cache, the stores, the stop and the award tool.
tags:
  - agents/history
date: 2026-12-25
---

# Security Audit

- A list read for an offline player stayed in memory, and a later save deleted awards made on another server. The central server now merges a save, and `PlayerAccountListener` (was `PlayerQuitListener`) drops the account on a join too. A read the account was dropped during is not kept.
- One failed start of SQLite stopped every save until a restart. `SqlAchievementStore#open` tries again on the next call.
- An award made again after a failed save answered "already unlocked". `AchievementCache` now knows which records are not stored, saves them again and answers the award as new.
- The last awards before a stop could be lost. `MCAchievementLifecycle` waits up to 10 seconds.
- `AwardAchievementTool#needsConfirmation` is true, so a text of a player cannot make the AI award something.
- MCLibs 0.7.0: `central_server.token` takes an issued key that signs each request, and the central address must use https.
- Checked: `./gradlew build` passes. No central server was run.
