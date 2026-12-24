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
updated: 2026-12-24
---

# Repository Rules

Module rules and verification for every change in this repository.

Module graph and scoping: [[gradle-multi-project|Gradle Multi-Project Rules]]. Threading:
[[async-and-threading|Async and Threading]]. Build commands:
`wiki/guides/building.md`.

## Module rules

* **`api` holds only contracts.** Interface, record and enum types. It contains no code
  that runs, schedules or loads. Every operation that can reach storage returns a
  `CompletableFuture`.
* **Shared code comes from MCLibs.** The account key, the `accounts` table, the agent contract
  and any scheduler a feature needs. It is a hard dependency, never shaded, and never copied
  here: [[0007-shared-code-from-mclibs]].
* **One API file.** `common/.../MCAchievementProvider` declares and documents the whole API and only
  delegates. The listener, AI tools and other plugins call it: [[0008-one-api-file]].
* **`common` is pure Java.** It may use `api`; it may not import a Bukkit, Paper or Folia
  type. It caches in RAM so a downstream module never reads the database for data already
  held, and it uses concurrent structures because Folia is multi-threaded.
  `ArchitectureBoundaryTest` enforces the storage boundary.
* **`tools` is pure Java.** It holds the AI tools, each an MCLibs `AgentTool`, and no
  MCAgents type.
* **`bukkit` compiles against `spigot-api`.** It is shared by SpigotMC, PaperMC and Folia,
  so it uses only the surface all three provide: no Adventure, no Paper-only types.
* **One universal jar, one entry point.** `MCAchievementPlugin` in `bukkit` is the `main`
  on every server. `platforms/engine` holds `plugin.yml` and `config.yml` and shades the
  jar; it has no code.
* **The family layout.** `api`, `common`, `tools`, `bukkit` and `platforms/engine`:
  [[0001-adopt-the-family-module-layout]].

## Verifying a change

Tests exist in `common`, `tools` and `platforms/engine` (`PluginDescriptorTest`). A change to
`api` or `bukkit` is verified by compilation and by the architecture boundary test. Verifying means
`./gradlew build` passes; for a change confined to the data layer, `./gradlew :common:test`.

## Version carriers

Never edit one of these on your own initiative.

| Carrier | Where |
|---|---|
| `project-version` | `gradle.properties` |
| Plugin manifest version | `platforms/engine/src/main/resources/plugin.yml`, interpolated from `project-version` |
| Gradle wrapper and plugin versions | `gradle/`, `build.gradle`, `settings.gradle` |
| Git tags and release drafts | GitHub releases |

A `wiki/logs/{Major}/{Minor}/{Patch}/` directory is also a version claim.

## Blast radius

* **Server code or resources.** Touches `bukkit` or `platforms/engine`, and therefore every
  server. Call this out explicitly in the pull request.
* **Pure API addition.** Confined to `common` (and `api` for a new model), with no server impact.
