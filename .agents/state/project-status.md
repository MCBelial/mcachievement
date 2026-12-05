---
name: Project Status
description: Current state of the mcachievement repository, including implemented capabilities, build and test health, and versions, as last verified.
tags:
  - agents/state
updated: 2026-12-05
---

# Project Status

> [!abstract] Snapshot
> mcachievement builds MCAchievement `0.5.0`, an achievement plugin with one universal jar for SpigotMC, PaperMC and Folia. Achievements are defined in `config.yml` and nothing awards them automatically yet. The agent docs were rebuilt on 2026-12-05; code and build files were not touched.

## Implemented Capabilities

- Per-account progress in SQLite (default) or memory, keyed by `(account_type, account_uuid, achievement_id)`: complete, see [[0005-player-accounts-in-shared-accounts-table]]
- Achievements defined under `achievements` in `config.yml`; `enable` ships `false`: complete, see [[0003-ship-disabled-by-default]]
- MCAgents soft dependency with three tools in category `achievement` (`ListAchievementsTool`, `MyProgressTool`, `AwardAchievementTool`): complete, see [[0004-permission-node-per-tool]]
- Asynchronous data layer with a RAM cache: complete, see [[async-and-threading]]
- Publish and Release GitHub workflows: complete, see [[release-workflows]]

## Build and Test Health

| Check | Command | Last Result | Verified |
|-------|---------|-------------|----------|
| Build and tests | `./gradlew build` | not run | 2026-12-05 |
| Common tests | `./gradlew :common:test` | not run | 2026-12-05 |

## Versions and Environment

- `project-version=0.5.0` in `gradle.properties`.
- Java 25 toolchain from the convention plugin applied in `build.gradle`; see [[gradle-multi-project]].
- Server APIs 26.3: `spigot-api 26.3-R0.1-SNAPSHOT` in `bukkit/build.gradle`, `folia-api 26.3.build.5-alpha` in `platforms/foliamc/build.gradle`.
- Runtime library in `plugin.yml`: `sqlite-jdbc 3.53.0.0`. Tests: JUnit `6.1.0`.
- Tests exist in `common` and `tools` only.

## Last Change

- [[2026-12-05-update-agent-docs|Update Agent Docs]]
