---
name: repository-rules
description: Rules specific to the mcachievement repository — module boundaries, what must not be introduced, and the build commands.
---

# Repository rules — mcachievement

This repository is **mcachievement**: a Minecraft achievement plugin for **SpigotMC**, **PaperMC** and
**Folia**, built as a Gradle multi-project and distributed as one shaded engine jar. It is
the sibling of `mcidentity`, which is a separate repository with its own conventions —
nothing but the shared instruction set is common to the two.

**Mode B — Consumer.** The shared instruction set comes from the
`lxagents-shared-instruction` connector, registered in `.mcp.json`. Nothing from `git/`,
`prompts/`, or `creators/` exists here, and nothing ever will.

## Build and test commands

| Command | Purpose |
|---|---|
| `./gradlew build` | Compile every module and run the test suite. |
| `./gradlew :common:test` | The data-layer tests, including the architecture boundary test. The fastest useful check. |
| `./gradlew :platforms:engine:shadowJar` | Build the universal shaded jar. |
| `./gradlew projects` | List the modules — see the silent-skip trap in the Gradle rules. |
| `./gradlew clean` | Deletes the **root** `build/` only, not each module's. |

The wrapper is committed; never invoke a system-installed `gradle`. The build is pinned to
Gradle 9.5.0 on a **Java 25** toolchain that the foojay resolver provisions automatically.

Tests exist in `common` only. A change to `api`, `bukkit`,
`platforms:engine` is verified by compilation and by the architecture boundary
test, not by a unit test of its own.

## Rules

* **`api` holds only contracts.** Interface, record, enum, and abstract class types. It
  contains no code that acts on its own — nothing that runs, schedules, or loads. Every
  operation returns a `CompletableFuture`. See
  [`gradle-multi-project.md`](gradle-multi-project.md) for the module graph.
* **`common` is pure Java.** It may use `api`; it may not import a Bukkit, Paper, or Folia
  type. It caches in RAM so a downstream module never reads the database for data already
  held, and it uses concurrent structures because Folia is multi-threaded.
* **`bukkit` compiles against `spigot-api`.** It is shared by SpigotMC, PaperMC and Folia,
  so it uses only the surface all three provide — no Adventure, no Paper-only types. Code
  that needs Paper or Folia lives in that platform module.
* **One universal jar, one `plugin.yml`.** `spigotmc`, `papermc` and `foliamc` are not released;
  they are bundled into `platforms/engine`, which detects the platform at runtime.
* **Never block the game thread.** See
  [`async-and-threading.md`](async-and-threading.md).
* **The MCAgents layout.** `api`, `common`, `bukkit`, `platforms:{spigotmc,papermc,foliamc,engine}`
  (and `tools` once it exists), as in every plugin of the family, by the owner's request of
  2026-11-08.
* **Versions.** Never edit `project-version` in `gradle.properties` on your own
  initiative. See `{shared}/rules/versioning.md`.

## What "verify" means here

Approving the plan is not approving the work, and a green build on one task is not a green
build on the next. Verifying means `./gradlew build` passes for the modules that task
touched — and for a change confined to the data layer, `:common:test`.

## Version carriers in this repository

`{shared}/rules/versioning.md` gates every one of these.

| Carrier | Where |
|---|---|
| `project-version` | `gradle.properties` |
| Plugin manifest version | every `platforms/*/src/main/resources/plugin.yml`, interpolated from `project-version` |
| Gradle wrapper and plugin versions | `gradle/`, `build.gradle`, `settings.gradle` |
| Git tags and release drafts | GitHub releases |

## Blast radius, on every branch and pull request

* **Engine / cross-platform adjustment** — touches `bukkit` or any
  platform module, and therefore the shaded engine jar. Call this out explicitly.
* **Pure API addition** — confined to `api` and `common`, with no platform impact. Lower
  risk, and reviewable on its own.
