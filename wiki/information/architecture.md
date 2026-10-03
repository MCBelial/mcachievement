# Architecture

Six Gradle modules in one direction. Nothing depends upwards.

```
api  <-  common  <-  platforms:bukkit:core  <-  {papermc, foliamc}  <-  platforms:bukkit:engine
```

`platforms` and `platforms/bukkit` are Gradle **container** projects. Gradle creates an
implicit project for every path segment in an `include` statement, and neither has a
`build.gradle` — the root `subprojects` block early-returns when the file is absent. Do not
add a build file to either; that guard is also what decides which modules publish.

## The modules

| Module | Depends on | Server API | What it holds |
|---|---|---|---|
| `:api` | nothing | none | Contracts only: `MCAchievementProvider`, the `Achievement` / `AchievementProgress` records, the `AchievementCategory` enum, `AchievementRegistry`, `AchievementStore`. Nothing in it runs, schedules, or loads. |
| `:common` | `api` (`compileOnly`) | none | The RAM-first async data layer: `AchievementCache`, `CachedAchievementRegistry`, `AchievementService`, `AsyncExecutor`, and the storage implementations. |
| `:platforms:bukkit:core` | `api`, `common` — both `api` | `paper-api` | Code shared by both servers: `PlatformScheduler`, `Schedulers`, `TranslatableText`. |
| `:platforms:bukkit:papermc` | `api`, `common`, `core` — all `compileOnly` | `paper-api` | `PaperPlatformScheduler`. Shaded to `MCAchievementPaperMC-<version>.jar`. |
| `:platforms:bukkit:foliamc` | `api`, `common`, `core` — all `compileOnly` | `folia-api` | `FoliaPlatformScheduler`. Shaded to `MCAchievementFoliaMC-<version>.jar`. |
| `:platforms:bukkit:engine` | all five, as `implementation` | `folia-api` | `MCAchievementEnginePlugin`, the `main:` in `plugin.yml`, and the shaded universal jar. |

Only `:api`, `:common`, and `:platforms:bukkit:core` publish to GitHub Packages — the root
`subprojects` guard returns early for every other module. `core` is the one re-exposer: it
declares `:api` and `:common` under `api` scoping, so a consumer of `core` receives both
transitively.

## Two server artifacts, not three

Three modules reference a server API, and only two distinct artifacts exist:

* **`core` and `papermc` compile against `paper-api`.** Every user-facing string in `core`
  must be a `Component.translatable()`, and Adventure is not in the Spigot API — so the
  Spigot API cannot satisfy what `core` is required to do. Paper is also a pinned release
  rather than a rotating snapshot, whose versions can disappear between one build and the
  next and present as an unreachable repository.
* **`foliamc` and `engine` compile against `folia-api` only.** Folia is a superset: it
  declares the Paper and Spigot capabilities, so it provides every Bukkit, Paper, and Folia
  type the bundled schedulers reference. Declaring all three at once is impossible — each
  provides that same capability and Gradle rejects them as a mutually exclusive conflict.
  Platform detection is a runtime check, so no compile-time Paper or Spigot dependency is
  needed by `engine`.

The Spigot API appears nowhere in the build.

Paper is safe for `core` on a Folia server because `folia-api` is a superset of `paper-api`:
Folia provides every type `core` was compiled against.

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

The two implementations are therefore currently identical, and that is stated in their
javadoc so a later reader does not take it for an oversight. They remain two classes: they
compile against different artifacts, and they are where the platforms will diverge.

`Schedulers` is a static access point installed once in `onEnable`, before any listener or
command can run. It is `volatile` because Folia's region threads read it after enable.

## The storage boundary

Platform modules reach storage **only** through `AchievementStorage`:

```java
final AchievementStore store = AchievementStorage.open(AchievementStorage.Backend.MEMORY);
```

`AchievementStorage` lives deliberately *outside* the `common.storage` package. It is a
factory: constructing the concrete backends is its entire job, and hiding that behind a
package boundary would be the only way to enforce the rule below — which it would then
break itself.

Java cannot express "public within this Gradle project", so the boundary is enforced by a
test. `ArchitectureBoundaryTest` reads the four platform modules' **sources** and fails the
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

`platforms:bukkit:engine` produces `MCAchievement-<version>.jar` with the Shadow plugin. Both
scheduler implementations are bundled, so the runtime platform choice needs no second
download — which is the point: the choice is made at enable time rather than install time.

`MCAchievementPaperMC-<version>.jar` and `MCAchievementFoliaMC-<version>.jar` are **intermediates, not
plugins**. Neither module carries resources of its own, so neither has a `plugin.yml` or a
main class; they exist so `engine` has something to bundle. `engine` wires the ordering
explicitly — its `compileJava` and `shadowJar` both depend on the two platform `shadowJar`
tasks — rather than relying on Gradle's heuristics. **Install `MCAchievement-<version>.jar` only.**

The build strictly excludes every `plugin.yml` that did not come from the engine's own
resources output, so the jar carries exactly one descriptor. Verify it after any change:

```bash
unzip -l platforms/bukkit/engine/build/libs/MCAchievement-*.jar | grep -c plugin.yml   # must print 1
```

This fails at server start rather than at build time, which is why it is worth checking by
hand.