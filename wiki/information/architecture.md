# Architecture

Four Gradle modules in one direction, the layout every plugin in the family uses. Nothing
depends upwards.

```
api  <-  common  <-  bukkit
api  <-  tools   <-  bukkit (compileOnly, bundled in the server jar)
```

The shared build logic comes from the
[MCEngine convention plugin](https://github.com/MCEngine/gradle-plugin)
(`io.github.mcengine.build-logic`), applied once in the root `build.gradle`. A module's own
build file holds only the dependencies it adds; a module that adds none has no build file.

## The modules

| Module | Depends on | Server API | What it holds |
|---|---|---|---|
| `:api` | nothing | none | Contracts only: the `Achievement`, `Trigger`, `Reward` and `AchievementProgress` records, their enums and `AchievementStore`. Nothing in it runs, schedules, or loads. |
| `:common` | `api` (`compileOnly`) | none | The RAM-first async data layer: `MCAchievementProvider` (the whole API), `AchievementCache`, `CachedAchievementRegistry`, `AchievementAwards`, `UnlockedAchievements`, `TriggerCounter`, `RewardRunner`, the actions behind commands and tools, and the storage implementations. |
| `:tools` | `api` (`compileOnly`) | none | The AI tools, each an MCLibs `AgentTool`. See [AI tools](../reference/ai-tools.md). |
| `:bukkit` | `api`, `common` — both `api` | `spigot-api` 26.4 | The plugin on every server: `MCAchievementLifecycle`, the command, the trigger and session listeners and what the AI tools need from the server. Holds `plugin.yml`, and builds the server jar. |

`:api`, `:common`, `:bukkit` and `:tools` publish to GitHub Packages as `mcachievement-api`,
`mcachievement-common`, `mcachievement-bukkit` and `mcachievement-tools`. `bukkit` is the one re-exposer: it
declares `:api` and `:common` under `api` scoping, so a consumer of `bukkit` receives both
transitively.

[MCLibs](https://github.com/MCEngine/mclibs) is a hard dependency of the plugin: the account
key, the shared `accounts` table and the agent contract come from it. The modules compile
against its libraries and never bundle them.

## One entry point

`MCAchievementLifecycle` in `bukkit` is what the plugin class starts on SpigotMC, PaperMC and Folia. It uses
only the API all three servers share, so nothing has to detect the server. Every database
call runs off the game thread and the result comes back as a future. A timer writes the counts and reads the definitions
every 30 seconds.

## The storage boundary

Server code reaches storage **only** through `AchievementStorage`:

```java
final AchievementStore local = AchievementStorage.open(AchievementStorage.Backend.SQLITE, file);
final AchievementStore shared = AchievementStorage.openCentral(url, token, timeoutSeconds);
```

`AchievementStorage` lives deliberately *outside* the `common.storage` package. It is a
factory: constructing the concrete backends is its entire job, and hiding that behind a
package boundary would be the only way to enforce the rule below — which it would then
break itself.

Java cannot express "public within this Gradle project", so the boundary is enforced by a
test. `ArchitectureBoundaryTest` reads the **sources** of `bukkit` and `platforms` and fails the
build when one of them names `InMemoryAchievementStore`, `SqlAchievementStore`,
`CentralAchievementStore`, `StorageException`, or anything in the `common.storage` and
`common.central` packages. The failure names a file
path and a line number.

When it fails, the fix is to add whatever the caller needs to `AchievementStorage` — never
to relax the rule. Server code that can construct a backend directly can also hold
its connections open, choose the backend for a server it does not own, or reach past the
contract into backend-specific types, and none of that would show up as a dependency
change.

Two further tests keep that test honest: `theScanReadsTheServerCode` fails when the scan finds
no sources, which would look like a clean pass, and `theFacadeIsNotItselfForbidden` fails when
the forbidden pattern is widened until obeying it is impossible.

## The data layer

`MCAchievementProvider` only delegates to the classes below. It is registered with Bukkit's
`ServicesManager`, and the listeners, commands and AI tools call it too. The SQLite store runs every statement on one
daemon thread of its own. The central store sends asynchronous HTTP requests, one write at a time
per account:

* **`AchievementCache`** publishes the **in-flight future**, not the value. N concurrent
  readers of a cold key produce one load, not N. A change is checked, applied and handed to
  the store as one step per account, so two awards at the same moment cannot both succeed.
* **`CachedAchievementRegistry`** holds the definitions read from the storage and is replaced
  whole on a change, so any thread may read it.
* **`TriggerCounter`** counts in memory only; an unlock is written at once.
* **`AchievementAwards`** unlocks in the cache first, then in the store, then gives the rewards.
* **`UnlockedAchievements`** answers what an account unlocked and its score.

## The universal jar

`bukkit` produces `MCAchievement-<version>.jar` with the Shadow plugin, the only jar
that is released. The same file runs on every server.
