# Overview

`mcachievement` is an achievement system for Minecraft servers running **SpigotMC**,
**PaperMC** or **Folia**. One jar serves all three.

Achievements are defined in the settings, progress is saved per account
to SQLite or the MCEngine central server, and they are awarded through the API or the MCAgents tools. What does not
exist yet is gameplay that awards them on its own, and a command that lists them — see
[What is not built yet](#what-is-not-built-yet).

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
* Loads achievement definitions from the settings once into a registry, and account
  progress through a RAM cache that loads through to the storage asynchronously.
* Keys progress by account, the player account for players, as described in
  [Accounts and storage](accounts-and-storage.md).
* Gives MCAgents' AI agents three achievement tools when MCAgents is installed — see
  [AI tools](../reference/ai-tools.md).
* Keeps every shared structure concurrent, because Folia ticks regions in parallel.

## What is not built yet

These are deliberate and are not bugs:

* **Nothing is awarded by gameplay events.** Achievements are defined in the settings and
  awarded through the API; no listener awards one on its own yet.
* **No command for achievements.** There are only `ask`, `chat` and the version check.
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