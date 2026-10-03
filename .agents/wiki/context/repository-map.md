---
name: agent-wiki-context-repository-map
description: Orientation for agents — what lives where in mcachievement, how to build and test it, and the build traps that fail silently.
---

# Repository map

Read this before touching anything. It is the orientation page: what is where, how to
build and test it, which paths are generated, and which failures are quiet.

The shared instruction set resolves through the `lxagents-shared-instruction` connector
registered in `.mcp.json`. This repository is a **consumer** — nothing from the shared
set is vendored here, and nothing should be.

## What this project is

`mcachievement` — a Minecraft achievement plugin for **PaperMC** and **Folia**, at
`https://github.com/MCBelial/mcachievement`. Gradle multi-project, Java 25, coordinates
`io.github.mcbelial`, distributed as a single shaded engine jar.

## Layout

```
api/                          pure Java — interface, record, enum, abstract class only.
                              Contracts, nothing that acts on its own. Every operation
                              returns a CompletableFuture.
common/                       pure Java — uses api/. Caches in RAM, loads through to
                              storage asynchronously. Concurrent structures throughout.
platforms/
  bukkit/
    core/                     shared Paper + Folia code. PlatformScheduler, and all
                              user-facing text as Component.translatable() with an
                              English fallback in code.
    papermc/                  Paper-only. PaperPlatformScheduler.
    foliamc/                  Folia-only. FoliaPlatformScheduler wiring the region,
                              entity, and global schedulers.
    engine/                   implements everything. One shaded universal jar, one
                              plugin.yml, runtime platform detection by reflection.
```

`platforms/` and `platforms/bukkit/` are Gradle *container* projects. They have **no**
`build.gradle` and that is deliberate — see the trap below.

## Build and test

| Command | Purpose |
|---|---|
| `./gradlew build` | Compile every module, run the tests. |
| `./gradlew :common:test` | Data-layer tests, including the architecture boundary test. |
| `./gradlew :platforms:bukkit:engine:shadowJar` | The universal jar. |
| `./gradlew :platforms:bukkit:engine:exportJar` | Copies it to the root `build/`, and to a test server when `ENGINE_PLUGIN_JAR_PATH` is set. Runs automatically. |
| `./gradlew projects` | Confirms every module registered. |
| `./gradlew clean` | Deletes the **root** `build/` only, not each module's. |

Never invoke a system-installed `gradle` — the wrapper is committed and pinned to 9.5.0.

## Entry points

* `platforms/bukkit/engine` — `MCAchievementEnginePlugin`, the `main:` in `plugin.yml`.
  It detects the platform at enable time and installs the matching scheduler.
* `platforms/bukkit/papermc` — `PaperPlatformScheduler`.
* `platforms/bukkit/foliamc` — `FoliaPlatformScheduler`.
* `api` — `MCAchievementProvider`, the entry point for third-party plugins.
* `common` — `AchievementService`, the RAM-first async data layer.

## Generated paths — leave these alone

* `build/`, `.gradle/` at the root and in every module.
* `**/build/`, `**/out/` — note that `out/` holds the ShadowJars worth keeping; the ignore
  rules deliberately do not exclude the ones you want.
* `.agents/plans/` — untracked working plans, excluded by `.gitignore`. Never staged.

## Traps

These fail **silently**. A green build is not evidence that they are fine.

* **A module without a `build.gradle` is skipped, not rejected.** The root `subprojects`
  block early-returns when the file is absent, which is how the `platforms/` and
  `platforms/bukkit/` containers stay out of the build. The same guard decides who
  publishes. A new module missing its build file exists on disk, is listed in
  `settings.gradle`, and contributes nothing. Check with `./gradlew projects`.
* **The architecture boundary test goes up to date and stops catching violations** if its
  `inputs.files(...)` declaration is lost from `common/build.gradle`. It reads the
  platform modules' *sources*, which are not on its compile classpath, so Gradle has no
  other way to know they changed. A green boundary test proves nothing unless those inputs
  are still declared.
* **A new platform module is picked up by the Gradle `fileTree` glob but not by the test
  itself**, which reads an explicit `PLATFORM_SOURCE_ROOTS` array. The test goes stale
  and passes, having read nothing. Each new module needs a row there.
* **`platforms/bukkit/core` compiles against `paper-api`, not the Spigot API.**
  `Component.translatable()` is Adventure, and the Spigot API does not provide it — so the
  Spigot API cannot satisfy what `core` is required to do. Paper is also a pinned release
  rather than a rotating snapshot, whose versions can vanish between one build and the next
  and present as an unreachable repository. Paper is safe for both targets because
  `folia-api` is a superset of `paper-api`: a Folia server provides every type `core` was
  compiled against.
* **Shading can produce two `plugin.yml` files.** The engine excludes every copy that did
  not come from its own resources output, and the usual way to break that is a new
  resource whose name collides with one in a dependency jar. It does not fail the build;
  it fails at server start. Verify with
  `unzip -l <jar> | grep -c plugin.yml`, which must print `1`.
* **`compileOnly` does not reach the test classpath.** Platform modules re-add
  `testImplementation project(':platforms:bukkit:core')` for exactly this reason.
* **Publishing credentials come from the environment**, `GITHUB_ACTOR` and
  `GITHUB_TOKEN`. They are never in the repository, and a publication without them fails
  rather than publishing anonymously.

## Not built yet

No storage backend, no achievement content, no `wiki/` documentation tree, no
`LICENSE`, and no CI. `common` is written against an interface so the backend stays a
later decision. See
[`../../memory/state/repository-state.md`](../../memory/state/repository-state.md) for the
current state.
