---
name: 2026-12-24 One API File
description: Task record for holding the whole MCAchievement API in MCAchievementProvider and adding agent skills.
tags:
  - agents/history
  - area/api
date: 2026-12-24
---

# One API File and Skills

**Status:** done on local branches, not pushed

## Goal

The owner wants one API class per plugin and skills that each stand alone.

## Tasks

| # | Title | Branch |
|---|---|---|
| 1 | The one API file | `refactor/provider-api` |
| 2 | Skills | `docs/agent-skill` |

## Progress

### Task 1: refactor/provider-api

- `MCAchievementProvider` is a class in `common`, see [[0008-one-api-file]].
- Removed the `api` interface, `AchievementService`, `AchievementRegistry` and `MCAchievementPlugin.provider()`.
- `registry()` became `definitions()`, `definition(id)` and `definitionsIn(category)`. `flush` and `forget` became `unload`.

### Task 2: docs/agent-skill

- Four user skills under `skills/`, their Java examples compiled against the built `api` and `common` jars.
- Added `add-provider-function`. The other repository skills now stand alone.
