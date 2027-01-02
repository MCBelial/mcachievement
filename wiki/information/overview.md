# Overview

`mcachievement` is an achievement system for Minecraft servers running **SpigotMC**,
**PaperMC** or **Folia**. One jar serves all three.

Operators and the AI create achievements while the server runs, gameplay counts towards them, and unlocking one can give
a reward of another plugin. Progress is saved per account to SQLite or the MCEngine central server. See
[Achievements](../guides/achievements.md).

## Who it is for

| You want to… | Start at |
|---|---|
| Run the plugin on a server | [Running the plugin](../guides/running-the-plugin.md) |
| Build it, or understand the build | [Building](../guides/building.md) |
| Write a plugin that reads or awards achievements | [API surface](../reference/api-surface.md) |
| Understand how the modules fit together | [Architecture](architecture.md) |

## What the plugin does today

* Registers an `MCAchievementProvider` through Bukkit's `ServicesManager` at enable time, so
  other plugins can obtain it rather than constructing it.
* Keeps achievement definitions in the storage and in memory, and account progress through a RAM cache that loads through
  to the storage asynchronously.
* Counts kills, broken blocks, crafting, fishing and joins, and gives rewards through tools of other plugins.
* Has commands to list, create, change, award and revoke achievements.
* Keys progress by account, the player account for players, as described in
  [Accounts and storage](accounts-and-storage.md).
* Gives MCAgents' AI agents achievement tools when MCAgents is installed — see
  [AI tools](../reference/ai-tools.md).
* Keeps every shared structure concurrent, because Folia ticks regions in parallel.

## What is not built yet

These are deliberate and are not bugs:

* **No menu.** Players read achievements with commands or the AI.
* **No storage of its own in MySQL or PostgreSQL.** To share progress between servers, use
  the central server, which can keep its data in either.

## Facts

| | |
|---|---|
| Group | `io.github.mcbelial` |
| Language | Java 25 |
| Build | Gradle 9.9.4, multi-project, wrapper committed |
| Targets | SpigotMC, PaperMC and Folia on Minecraft 26.3 or 26.4, from one shaded jar |
| Server jar | `MCAchievement-<version>.jar` |
| Repository | <https://github.com/MCBelial/mcachievement> |