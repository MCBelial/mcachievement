---
name: Agent Entry File
description: Summary of the MCAchievement repository and navigation to its detailed agent files.
---

# AGENTS.md

MCAchievement is an achievement plugin for SpigotMC, PaperMC and Folia, built as a Gradle
multi-project and shipped as one shaded engine jar. Achievements are defined in
`config.yml`, progress is stored per account in SQLite, and MCAgents agents can list and
award achievements through AI tools.

## Modules

`api` (contracts only), `common` (pure Java service, cache and storage), `tools`
(MCAgents AI tools), `bukkit` (shared plugin code and the scheduler abstraction), and
`platforms:{spigotmc,papermc,foliamc,engine}`, where `engine` shades everything into the
released jar.

## Key boundaries

* What each module may hold, verification, version carriers:
  [repository rules](.agents/rules/repository.md).
* Module scoping, publishing and shading:
  [Gradle multi-project rules](.agents/rules/gradle-multi-project.md).
* Never block the game thread; schedule through `PlatformScheduler`:
  [async and threading](.agents/rules/async-and-threading.md).

## Navigation

* [Repository map](.agents/wiki/context/repository-map.md) for orientation and silent traps.
* [Root index](.agents/index/root-index.md) routes to every index.
* [Skills index](.agents/index/skills-index.md) lists step-by-step tasks, such as adding an AI tool.
* [Memory index](.agents/index/memory-index.md) lists task records and live state; read it each session.

Branching, commits, pull requests and the plan workflow follow the owner's shared
conventions and are not restated in this repository.
