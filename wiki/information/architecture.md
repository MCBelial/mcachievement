# Architecture

Eight Gradle modules in one direction, the layout every plugin in the family uses. Nothing
depends upwards.

```
api  <-  common  <-  bukkit  <-  {spigotmc, papermc, foliamc}  <-  platforms:engine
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
| `:bukkit` | `api`, `common` — both `api` | `spigot-api` 26.3 | Code shared by every server: `AbstractMCAchievementPlugin` (the whole lifecycle), `PlatformScheduler`, `Schedulers`, and `BukkitPlatformScheduler` for SpigotMC. |
| `:platforms:spigotmc` | `api`, `common`, `bukkit` — all `compileOnly` | `spigot-api` 26.3 | `MCAchievementPlugin` with the Bukkit scheduler. Shaded to `MCAchievementSpigotMC-<version>.jar`. |
| `:platforms:papermc` | `api`, `common`, `bukkit` — all `compileOnly` | `paper-api` 26.3 | `MCAchievementPlugin` and `PaperPlatformScheduler`. Shaded to `MCAchievementPaperMC-<version>.jar`. |
| `:platforms:foliamc` | `api`, `common`, `bukkit` — all `compileOnly` | `folia-api` 26.3 | `MCAchievementPlugin` and `FoliaPlatformScheduler`. Shaded to `MCAchievementFoliaMC-<version>.jar`. |
| `:platforms:engine` | all seven, as `implementation` | `folia-api` 26.3 | `MCAchievementEnginePlugin`, the `main:` in the released `plugin.yml`, and the shaded universal jar. |

`:api`, `:common`, `:bukkit` and `:tools` publish to GitHub Packages as `mcachievement-api`,
`mcachievement-common`, `mcachievement-bukkit` and `mcachievement-tools`. `bukkit` is the one re-exposer: it
declares `:api` and `:common` under `api` scoping, so a consumer of `bukkit` receives both
transitively.

## One lifecycle, four entry points

`AbstractMCAchievementPlugin` in `bukkit` owns enable and disable. The three platform
plugins and the engine extend it and supply one thing, the scheduler:

| Entry point | Scheduler |
|---|---|
| `spigotmc.MCAchievementPlugin` | `BukkitPlatformScheduler` |
| `papermc.MCAchievementPlugin` | `PaperPlatformScheduler` |
| `foliamc.MCAchievementPlugin` | `FoliaPlatformScheduler` |
| `engine.MCAchievementEnginePlugin` | detected at enable: Folia, then Paper, then Spigot |

The engine compiles against `folia-api` only. Folia declares the Paper and Spigot
capabilities, so it provides every type the bundled schedulers reference, and declaring all
three at once is a mutually exclusive capability conflict Gradle rejects. Detection is a
runtime class check, so no compile-time Paper or Spigot dependency is needed by `engine`.

## Scheduling

`PlatformScheduler` is the whole abstraction, and it has five methods:

| Method | Question it answers |
|---|---|
| `runForEntity(entity, task, retired)` | The work belongs to this entity's thread. |
| `runAtLocation(location, task)` | The work belongs to the region ticking this coordinate. |
| `runGlobal(task)` | The work belongs to no particular region. |
| `runAsync(task)` | The work touches no world state at all. |
| `runAsyncAtFixedRate(task, initialDelay, period)` | A repeating background job. |

The entity / location / global distinction is the reason this abstraction exists at all.
Folia replaces the single main thread with independently ticking regions, so "run this on
the thread that owns the data" has three different answers depending on whether the data is
attached to an entity, to a coordinate, or to nothing.

**`PaperPlatformScheduler` uses Paper's region-aware schedulers, not `BukkitScheduler`.**
Paper has backported Folia's scheduler surface: at the pinned versions, `paper-api` and
`folia-api` expose a byte-identical `Server#getRegionScheduler()`,
`getGlobalRegionScheduler()`, `getAsyncScheduler()`, and `Entity#getScheduler()`, all in
`io.papermc.paper.threadedregions.scheduler`. The classic `BukkitScheduler.runTask` throws
when called off the main thread, and hopping back from `runAsync` is exactly the pattern
this plugin depends on.

The Paper and Folia implementations are therefore currently identical, and that is stated
in their javadoc so a later reader does not take it for an oversight. They remain two
classes: they compile against different artifacts, and they are where the platforms will
diverge.

**`BukkitPlatformScheduler` is the SpigotMC answer.** Spigot has one main thread and only
`BukkitScheduler`, so entity, location and global work all run there through `runTask`,
which accepts a call from any thread. Async work uses `runTaskAsynchronously`, and the
repeating job converts its milliseconds to ticks.

`Schedulers` is a static access point installed once in `onEnable`, before any listener or
command can run. It is `volatile` because Folia's region threads read it after enable.

## The storage boundary

Platform modules reach storage **only** through `AchievementStorage`:

```java
final AchievementStore store = AchievementStorage.open(AchievementStorage.Backend.SQLITE, file);
```

`AchievementStorage` lives deliberately *outside* the `common.storage` package. It is a
factory: constructing the concrete backends is its entire job, and hiding that behind a
package boundary would be the only way to enforce the rule below — which it would then
break itself.

Java cannot express "public within this Gradle project", so the boundary is enforced by a
test. `ArchitectureBoundaryTest` reads the `bukkit` and platform modules' **sources** and fails the
build when one of them names `InMemoryAchievementStore`, `SqlAchievementStore`,
`StorageException`, or anything in the `common.storage` package. The failure names a file
path and a line number.

When it fails, the fix is to add whatever the caller needs to `AchievementStorage` — never
to relax the rule. A platform module that can construct a backend directly can also hold
its connections open, choose the backend for a server it does not own, or reach past the
contract into backend-specific types, and none of that would show up as a dependency
change.

Three further tests keep that test honest, because each has a failure mode that looks like a
clean pass:

| Test | Fails when |
|---|---|
| `everyPlatformModuleIsCovered` | A module has a `build.gradle` but no row in `PLATFORM_SOURCE_ROOTS` — its sources are read by nothing. |
| `everyDeclaredRootExists` | A declared source root does not exist, so the scan reads no files. |
| `theFacadeIsNotItselfForbidden` | The forbidden pattern is widened until obeying it is impossible. |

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

`platforms:engine` produces `MCAchievement-<version>.jar` with the Shadow plugin. All three
scheduler implementations are bundled, so the runtime platform choice needs no second
download — the choice is made at enable time rather than install time.

`MCAchievementSpigotMC`, `MCAchievementPaperMC` and `MCAchievementFoliaMC` jars are built
too, each with its own `plugin.yml`, but they are **intermediates**: they hold only their own
classes and do not bundle `api`, `common`, `bukkit` or `tools`, so they do not run on their
own. They exist so `engine` has something to bundle. `engine` wires the
ordering explicitly — its `compileJava` and `shadowJar` both depend on the three platform
`shadowJar` tasks. **Install `MCAchievement-<version>.jar`, the one the release attaches.**

The build strictly excludes every `plugin.yml` and `config.yml` that did not come from the
engine's own resources output, so the jar carries exactly one descriptor. Verify it after
any change:

```bash
unzip -l platforms/engine/build/libs/MCAchievement-*.jar | grep -c plugin.yml   # must print 1
```

This fails at server start rather than at build time, which is why it is worth checking by
hand.
