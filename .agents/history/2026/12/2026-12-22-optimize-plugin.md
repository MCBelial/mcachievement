---
name: 2026-12-22 Optimize Plugin
description: Task record for building MCAchievement with build-logic 0.3.0 from one platform module, removing unused code, taking shared code from MCLibs and fixing awards; closes with release 0.6.0.
tags:
  - agents/history
  - area/build
date: 2026-12-22
---

# Optimize Plugin

**Status:** done, merged through release 0.6.0

## Goal

Less code to maintain with the same behaviour: the build comes from the convention plugin, one platform module is left, code without a caller is gone, and code other MCEngine family plugins also carry comes from the MCLibs plugin.

## Tasks

| # | Title | Branch | Scope |
|---|---|---|---|
| 1 | Build with the convention plugin only | `build/convention-plugin` | Gradle files, `platforms/`, the unused scheduler layer |
| 2 | Use MCLibs for shared code and remove dead code | `refactor/single-responsibility` | every module, `plugin.yml` |
| 3 | Award once, and load accounts with memory storage | `fix/award-race` | `common`, `config.yml` |
| 4 | Release 0.6.0 | `release/0.6.0` | version, changelog, human docs |

## Progress

### Task 1: build/convention-plugin

- The scheduler layer is gone: `PlatformScheduler`, `PlatformTask`, `Schedulers` and the three implementations. Nothing scheduled anything. A feature that needs a scheduler uses the one in MCLibs.
- `platforms/spigotmc`, `platforms/papermc` and `platforms/foliamc` are gone. Only the engine jar was ever released. `MCAchievementPlugin` in `bukkit` is the entry point on every server, and `platforms/engine` holds only resources.
- `ArchitectureBoundaryTest` finds its sources by walking `bukkit` and `platforms` instead of listing module folders, so a new module cannot be missed.
- `io.github.mcengine.build-logic` 0.3.0 comes from the Gradle Plugin Portal and supplies what the module build files configured before. Only `common` and `tools` still have one.
- `./gradlew build` passes, and the engine jar holds the same resources and classes as before apart from what is listed here.

### Task 2: refactor/single-responsibility

- Code without a caller is gone: `AsyncExecutor`, whose pool nothing used, the asynchronous load of `AchievementRegistry`, `AchievementStore#loadAll`, and unused members of `Achievement`, `AchievementProgress` and `AchievementCache`.
- `AchievementStore` is an interface: the checks it carried repeated the ones `AchievementProgress` makes.
- `AchievementServiceTest` covers awards and scores, which had no test.
- MCLibs supplies `Account`, `AccountTypes` and the `accounts` statement, which was byte-identical to the one deleted here: [[0007-shared-code-from-mclibs]].
- The three tools implement the MCLibs `AgentTool` and are registered through `AgentServices`. `PluginTool`, `ToolCaller`, `MCAgentsToolAdapter` and `MCAgentsToolRegistrar` are gone. Names and permission nodes are unchanged, and `ToolPermissionTest` locks the nodes.
- `PlayerAccounts` and `AccountBinding` are gone: they had one implementation, and `Account.player` says the same.
- A `config.yml` without an `enable` key counts as off. Reading it as on was a fallback for configs older than 0.3.1.

### Task 3: fix/award-race

- With `database.type: memory` no account ever loaded: the load ended inside `ConcurrentHashMap#computeIfAbsent`, whose map its own callback changed. `AchievementCache#get` publishes the future before it starts the load.
- Two awards of one achievement at the same moment both succeeded, and the second overwrote the unlock time. `AchievementCache#update` checks, changes and hands over the save as one step per account.
- An award that met the player leaving wrote only the new achievement and erased the stored ones. An account that left the cache is loaded again first.
- Saves of one account reach the store in the order of the changes, so an older snapshot cannot overwrite a newer one.
- `AchievementServiceTest` has a test for each of the first three, which failed before.
- The `config.yml` comment no longer claims that a 0.1.0 table is migrated.

### Task 4: release/0.6.0

- `project-version` is 0.6.0, with `wiki/logs/0/6/0/CHANGELOG.md`.
- The human docs no longer name a version; they still said 0.2.0.
- `./gradlew build` passes. Not run on a live server.
