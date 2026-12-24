---
name: Project Status
description: Current state of the mcachievement repository, including implemented capabilities, build and test health, and versions, as last verified.
tags:
  - agents/state
updated: 2026-12-24
---

# Project Status

> [!abstract] Snapshot
> mcachievement builds MCAchievement `0.8.0`, an achievement plugin with one universal jar for SpigotMC, PaperMC and Folia. Achievements are defined in `config.yml` and nothing awards them automatically yet. It needs the MCLibs plugin.

## Implemented Capabilities

- Skills for plugin developers under `skills/`: complete
- One API file, `MCAchievementProvider`, registered with `ServicesManager`: complete, see [[0008-one-api-file]]
- Per-account progress in SQLite (default), on the central server (`MCEngine/server-axum` 1.0.0 or newer) or in memory, keyed by `(account_type, account_uuid, achievement_id)`: complete, see [[0005-player-accounts-in-shared-accounts-table]] and [[0009-central-server-storage]]
- Achievements defined under `achievements` in `config.yml`; `enable` ships `false`: complete, see [[0003-ship-disabled-by-default]]
- MCAgents soft dependency with three tools in category `achievement` (`ListAchievementsTool`, `MyProgressTool`, `AwardAchievementTool`): complete, see [[0004-permission-node-per-tool]]
- Asynchronous data layer with a RAM cache: complete, see [[async-and-threading]]
- Publish and Release GitHub workflows: complete, see [[release-workflows]]
- `/mcachievement version check` and one check after every server start, through `PluginVersions` of MCLibs.

## Build and Test Health

| Check | Command | Last Result | Verified |
|-------|---------|-------------|----------|
| Build and tests | `./gradlew build` | passed | 2026-12-24 |
| Common tests | `./gradlew :common:test` | passed | 2026-12-24 |

## Versions and Environment

- `project-version=0.8.0` in `gradle.properties`.
- Java 25 toolchain from the convention plugin applied in `build.gradle`; see [[gradle-multi-project]].
- Server APIs, set by the convention plugin: `spigot-api` 26.4 for `bukkit`, `folia-api` 26.3 for `platforms/engine`.
- The SQLite driver comes from MCLibs `0.5.0`. Tests: JUnit `6.1.3`, set by the convention plugin.
- Tests exist in `common`, `tools` and `platforms/engine`.
- Shared code from MCLibs `0.5.0` (`compileOnly`, `depend`): see [[0007-shared-code-from-mclibs]].

## Last Change

- [[2026-12-24-version-check|Plugin Class and Version Check]]
