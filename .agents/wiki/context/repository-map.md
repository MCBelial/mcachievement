---
name: Repository Map
description: Orientation for agents working in MCAchievement, covering where to start reading, which paths are generated and which failures are silent.
---

# Repository Map

MCAchievement is published as `MCBelial/mcachievement`, group `io.github.mcbelial`, root
package `io.github.mcbelial.mcachievement`. The facts about the project live once in
`wiki/` and are linked here, not restated.

| You need | Read |
|---|---|
| What this project is, and its current limits | [`wiki/information/overview.md`](../../../wiki/information/overview.md) |
| The module graph, scheduling, the storage boundary | [`wiki/information/architecture.md`](../../../wiki/information/architecture.md) |
| Build and test commands, the jar location | [`wiki/guides/building.md`](../../../wiki/guides/building.md) |
| How a release is cut | [`wiki/guides/releasing.md`](../../../wiki/guides/releasing.md) |
| Running it on a server | [`wiki/guides/running-the-plugin.md`](../../../wiki/guides/running-the-plugin.md) |
| The public API | [`wiki/reference/api-surface.md`](../../../wiki/reference/api-surface.md) |
| The storage boundary test, and why it goes stale | [`wiki/guides/building.md`](../../../wiki/guides/building.md#two-silent-failures-worth-knowing-about) |
| Agent-only rules | [`../../index/rules-index.md`](../../index/rules-index.md) |
| What is built and what is not | [`../../memory/state/repository-state.md`](../../memory/state/repository-state.md) |

## Start reading here

| Working on | Read first |
|---|---|
| Storage or the cache | `common/.../AchievementService.java`, then `common/.../cache/AchievementCache.java` |
| Scheduling or platform support | `bukkit/.../scheduler/PlatformScheduler.java`, then the three implementations |
| The plugin lifecycle | `bukkit/.../AbstractMCAchievementPlugin.java`, then `platforms/engine/.../MCAchievementEnginePlugin.java` |
| Anything a third-party plugin calls | `MCAchievementProvider` in `api/` |
| The build | `settings.gradle`, then the root `build.gradle` |

## Generated paths, leave these alone

* `build/`, `.gradle/` at the root and in every module.
* `**/build/`, `**/out/`.
* `.agents/plans/`, untracked working plans excluded by `.gitignore`.

## Silent traps

A green build is not evidence that these are fine.

* **A module without a `build.gradle` contributes nothing.** The `platforms/` container has
  none on purpose. A module listed in `settings.gradle` but missing its build file, or
  missing from `publishedModules` in the root `mcengineBuild` block when it needs it,
  builds green and does nothing. Check with `./gradlew projects`.
* **A `NO-SOURCE` compile proves nothing.** A module with no sources compiles against an
  unresolvable dependency. Verify with
  `./gradlew :module:dependencies --configuration compileClasspath`.
