---
name: Repository Map
description: Where to start reading in mcachievement, which paths are generated and which failures are silent.
tags:
  - agents/domain
  - area/architecture
related:
  - "[[repository-rules]]"
  - "[[gradle-multi-project]]"
source-paths:
  - settings.gradle
  - build.gradle
  - api/
  - common/
  - bukkit/
  - platforms/
updated: 2026-12-24
---

# Repository Map

Orientation for `mcachievement`: published as `MCBelial/mcachievement`, group `io.github.mcbelial`, root package `io.github.mcbelial.mcachievement`.

The facts about the project live once in
`wiki/` and are referenced here by path, not restated.

| You need | Read |
|---|---|
| What this project is, and its current limits | `wiki/information/overview.md` |
| The module graph and the storage boundary | `wiki/information/architecture.md` |
| Build and test commands, the jar location | `wiki/guides/building.md` |
| How a release is cut | `wiki/guides/releasing.md` |
| Running it on a server | `wiki/guides/running-the-plugin.md` |
| The public API | `wiki/reference/api-surface.md` |
| The storage boundary test, and why it goes stale | `wiki/guides/building.md` |
| Agent-only rules | [[repository-rules]], [[async-and-threading]], [[gradle-multi-project]] |
| What is built and what is not | [[project-status]], [[open-work]] |

## Start reading here

| Working on | Read first |
|---|---|
| Storage or the cache | `common/.../AchievementAwards.java`, then `common/.../cache/AchievementCache.java` |
| The plugin lifecycle | `bukkit/.../MCAchievementLifecycle.java` |
| Anything a third-party plugin calls | `MCAchievementProvider` in `common/`, the one API file |
| The build | `settings.gradle`, then the root `build.gradle` |

## Generated paths, leave these alone

* `build/`, `.gradle/` at the root and in every module.
* `**/build/`, `**/out/`.
* `.agents/plans/`, untracked working plans excluded by `.gitignore`.

## Silent traps

A green build is not evidence that these are fine.

* **A module missing from `publishedModules`** in the root `mcengineBuild` block builds green
  and is never published. `api`, `common` and `bukkit` are in it by default.
* **A `NO-SOURCE` compile proves nothing.** A module with no sources compiles against an
  unresolvable dependency. Verify with
  `./gradlew :module:dependencies --configuration compileClasspath`.
