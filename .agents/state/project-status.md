---
name: Project Status
description: Current state of the mcachievement repository, including implemented capabilities, build and test health, and versions, as last verified.
tags:
  - agents/state
updated: 2027-01-02
---

# Project Status

> [!abstract] Snapshot
> mcachievement builds MCAchievement `0.17.0`, an achievement plugin with one universal jar for SpigotMC, PaperMC and Folia. Achievements are created at run time, game events count towards them and unlocks give rewards. It needs the MCLibs plugin.

## Implemented Capabilities

- Skills for plugin developers under `skills/`: complete
- One API file, `MCAchievementProvider`, registered with `ServicesManager`: complete, see [[0008-one-api-file]]
- Per-account progress in SQLite (default), on the central server (`MCEngine/server-axum` with the definition routes) or in memory, keyed by `(account_type, account_uuid, achievement_id, scope)`: complete, see [[0005-player-accounts-in-shared-accounts-table]] and [[0009-central-server-storage]]
- Definitions, triggers, rewards and per-realm progress: complete, see [[0013-definitions-in-the-storage]]
- The plugin runs as soon as it is installed: complete, see [[0011-runs-by-default]]
- MCAgents soft dependency with eleven tools in category `achievement`: complete, see [[0004-permission-node-per-tool]]
- Asynchronous data layer with a RAM cache: complete, see [[async-and-threading]]
- Publish and Release GitHub workflows: complete, see [[release-workflows]]
- `/mcachievement version check` and one check after every server start, through `PluginVersions` of MCLibs.
- `/mcachievement ask` and `/mcachievement chat`, and settings in the database of MCLibs: complete, see [[0012-settings-from-mclibs]]
- `/mcachievement log`, and every change in the event and audit log of MCLibs: complete, see [[2026-12-28-event-and-audit-log]]

## Build and Test Health

| Check | Command | Last Result | Verified |
|-------|---------|-------------|----------|
| Build and tests | `./gradlew build` | passed | 2026-12-28 |
| Compile and tests, Java 21 and Paper 1.21 API | `publishToMavenLocal test` | passed | 2027-01-02 |
| Common tests | `./gradlew :common:test` | passed | 2026-12-25 |

## Versions and Environment

- `project-version=0.17.0` in `gradle.properties`.
- Java 25 toolchain from the convention plugin applied in `build.gradle`; see [[gradle-multi-project]].
- Server APIs, set by the convention plugin: `spigot-api` 26.4 for `bukkit`.
- The SQLite driver comes from MCLibs `0.16.0`. Tests: JUnit `6.1.3`, set by the convention plugin.
- Tests exist in `common`, `tools` and `bukkit`.
- Shared code from MCLibs `0.16.0` (`compileOnly`, `depend`): see [[0007-shared-code-from-mclibs]].

## Last Change

- [[2027-01-02-checked-rewards|Checked Rewards and Unlock Message]]
- [[2027-01-02-achievements-and-rewards|Achievements and Rewards]]
