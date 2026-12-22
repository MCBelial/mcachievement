# Architecture

Five Gradle modules in one direction, the layout every plugin in the family uses. Nothing
depends upwards.

```
api  <-  common  <-  bukkit  <-  platforms:engine
api  <-  tools   <-  bukkit (compileOnly), engine (bundled)
```

`platforms` is a Gradle **container** project with no `build.gradle` of its own. The shared
build logic comes from the [MCEngine convention plugin](https://github.com/MCEngine/gradle-plugin)
(`io.github.mcengine.build-logic`), applied once in the root `build.gradle`: it sets the
group and version from `gradle.properties`, Maven Central, the Java 25 toolchain, UTF-8,
GitHub Packages publishing for `api`, `common`, `bukkit` and `tools`, and Shadow for every module
that applies it.

## The modules

| Module | Depends on | Server API | What it holds |
|---|---|---|---|
| `:api` | nothing | none | Contracts only: `MCAchievementProvider`, the `Achievement` / `AchievementProgress` records, the `AchievementCategory` enum, `AchievementRegistry`, `AchievementStore`. Nothing in it runs, schedules, or loads. |
| `:common` | `api` (`compileOnly`) | none | The RAM-first async data layer: `AchievementCache`, `CachedAchievementRegistry`, `AchievementService`, `AsyncExecutor`, and the storage implementations. |
| `:tools` | `api` (`compileOnly`) | none | The MCAgents tools and `MCAgentsToolAdapter`, which proxies MCAgents' `AITool` by reflection. See [AI tools](../reference/ai-tools.md). |
| `:bukkit` | `api`, `common` — both `api` | `spigot-api` 26.3 | The plugin on every server: `MCAchievementPlugin`, the config readers, the quit listener and the MCAgents bridge. |
| `:platforms:engine` | the other four, bundled | none | `plugin.yml`, `config.yml` and the released jar. No code. |

`:api`, `:common`, `:bukkit` and `:tools` publish to GitHub Packages as `mcachievement-api`,
`mcachievement-common`, `mcachievement-bukkit` and `mcachievement-tools`. `bukkit` is the one re-exposer: it
declares `:api` and `:common` under `api` scoping, so a consumer of `bukkit` receives both
transitively.

## One entry point

`MCAchievementPlugin` in `bukkit` is the plugin class on SpigotMC, PaperMC and Folia. It uses
only the API all three servers share, so nothing has to detect the server. It schedules
nothing on a server thread: every database call runs on the store's own thread, and the
result comes back as a future.

## The storage boundary

Server code reaches storage **only** through `AchievementStorage`:

```java
final AchievementStore store = AchievementStorage.open(AchievementStorage.Backend.SQLITE, file);
```

`AchievementStorage` lives deliberately *outside* the `common.storage` package. It is a
factory: constructing the concrete backends is its entire job, and hiding that behind a
package boundary would be the only way to enforce the rule below — which it would then
break itself.

Java cannot express "public within this Gradle project", so the boundary is enforced by a
test. `ArchitectureBoundaryTest` reads the **sources** of `bukkit` and `platforms` and fails the
build when one of them names `InMemoryAchievementStore`, `SqlAchievementStore`,
`StorageException`, or anything in the `common.storage` package. The failure names a file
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

Three classes, each solving a specific problem:

* **`AchievementCache`** publishes the **in-flight future**, not the value. N concurrent
  readers of a cold key produce one load, not N.
* **`CachedAchievementRegistry`** guards its load with a compare-and-set, so the same
  property holds across threads. Folia runs regions in parallel, which is why every shared
  structure in `common` is concurrent.
* **`AchievementService`** is the `MCAchievementProvider` implementation. It updates the
  cache **before** it touches storage, so a player sees an unlock on the next read while the
  write is still in flight; the returned future completes when the write is durable.

`AsyncExecutor` owns the one shared daemon pool.

## The universal jar

`platforms:engine` produces `MCAchievement-<version>.jar` with the Shadow plugin, the only jar
that is released. The same file runs on every server.
