---
name: 0008 One API File
description: MCAchievementProvider is a class in common that holds the whole API, only delegates, and is found through Bukkit's ServicesManager.
tags:
  - agents/decision
date: 2026-12-24
status: accepted
related:
  - "[[repository-rules]]"
  - "[[async-and-threading]]"
---

# 0008 One API File

## Context

The API was an interface in `api`, a second copy in `AchievementService` with `flush` and `forget` outside the interface, and a registry interface handed out by a getter.

## Decision

`common/.../MCAchievementProvider` is a final class and the only place an API function is declared and documented. A function delegates to one class: `AchievementCache`, `CachedAchievementRegistry`, `UnlockedAchievements` or `AchievementAwards`. The interface, `AchievementService`, `AchievementRegistry` and `MCAchievementPlugin.provider()` are removed. `AchievementStore` stays in `api`. The quit listener calls `unload`.

## Consequences

- Other plugins compile against `mcachievement-common` and `mcachievement-api`, and import the provider from `common`. This breaks consumers.
- `ArchitectureBoundaryTest` fails when work is put into the provider.
