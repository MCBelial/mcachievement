---
name: Repository Rules
description: What each mcachievement module may hold, how to verify a change, the version carriers and the blast radius of a change.
tags:
  - agents/domain
  - area/architecture
related:
  - "[[gradle-multi-project]]"
  - "[[async-and-threading]]"
  - "[[repository-map]]"
source-paths:
  - api/
  - common/
  - tools/
  - bukkit/
  - platforms/
  - gradle.properties
updated: 2026-12-05
---

# Repository Rules

Module rules and verification for every change in this repository.

Module graph and scoping: [[gradle-multi-project|Gradle Multi-Project Rules]]. Threading:
[[async-and-threading|Async and Threading]]. Build commands:
`wiki/guides/building.md`.

## Module rules

* **`api` holds only contracts.** Interface, record, enum and abstract class types. It
  contains no code that runs, schedules or loads. Every operation returns a
  `CompletableFuture`.
* **`common` is pure Java.** It may use `api`; it may not import a Bukkit, Paper or Folia
  type. It caches in RAM so a downstream module never reads the database for data already
  held, and it uses concurrent structures because Folia is multi-threaded.
  `ArchitectureBoundaryTest` enforces the storage boundary.
* **`tools` is pure Java.** It holds the MCAgents tools and has no MCAgents compile
  dependency.
* **`bukkit` compiles against `spigot-api`.** It is shared by SpigotMC, PaperMC and Folia,
  so it uses only the surface all three provide: no Adventure, no Paper-only types. Code
  that needs Paper or Folia lives in that platform module.
* **One universal jar, one `plugin.yml`.** `spigotmc`, `papermc` and `foliamc` are not
  released on their own; they are bundled into `platforms/engine`, which detects the
  platform at runtime.
* **The MCAgents layout.** `api`, `common`, `bukkit`, `tools` and
  `platforms:{spigotmc,papermc,foliamc,engine}`, as in every plugin of the family, by the
  owner's request of 2026-11-08.

## Verifying a change

Tests exist in `common` and `tools`. A change to `api`, `bukkit` or a platform module is
verified by compilation and by the architecture boundary test. Verifying means
`./gradlew build` passes; for a change confined to the data layer, `./gradlew :common:test`.

## Version carriers

Never edit one of these on your own initiative.

| Carrier | Where |
|---|---|
| `project-version` | `gradle.properties` |
| Plugin manifest version | every `platforms/*/src/main/resources/plugin.yml`, interpolated from `project-version` |
| Gradle wrapper and plugin versions | `gradle/`, `build.gradle`, `settings.gradle` |
| Git tags and release drafts | GitHub releases |

A `wiki/logs/{Major}/{Minor}/{Patch}/` directory is also a version claim.

## Blast radius

* **Engine or cross-platform adjustment.** Touches `bukkit` or any platform module, and
  therefore the shaded engine jar. Call this out explicitly in the pull request.
* **Pure API addition.** Confined to `api` and `common`, with no platform impact.
