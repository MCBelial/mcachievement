# Overview

`mcachievement` is an achievement system for Minecraft servers running **PaperMC** or
**Folia**. One jar serves both: the plugin identifies the server it is running on at enable
time and installs the matching scheduler, so a server owner never has to choose or install
a second build.

At `0.1.0` the plugin is the **scaffold and the contracts**. The module graph, the
scheduler abstraction, the cached data layer, the storage boundary, and the public API all
exist and are tested. What does not exist yet is achievement content and a persistent
storage backend — see [What is not built yet](#what-is-not-built-yet).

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
* Loads achievement definitions from `config.yml` once into a registry, and account
  progress through a RAM cache that loads through to SQLite asynchronously.
* Keys progress by account — a player's active MCIdentity identity when MCIdentity is
  installed, the player otherwise — as described in
  [Accounts and storage](accounts-and-storage.md).
* Gives MCAgents' AI agents three achievement tools when MCAgents is installed — see
  [AI tools](../reference/ai-tools.md).
* Keeps every shared structure concurrent, because Folia ticks regions in parallel.

## What is not built yet

These are deliberate and are not bugs:

* **Nothing is awarded by gameplay events.** Achievements are defined in `config.yml` and
  awarded through the API; no listener awards one on its own yet.
* **No commands.** Not designed yet.
* **SQLite and memory storage only.** MySQL, PostgreSQL and the central server are not
  offered.
* **No `LICENSE`.** A license type, holder, and year are legal statements and are never
  invented by an agent. The owner has to supply one.

## Facts

| | |
|---|---|
| Coordinates | `io.github.mcbelial`, version `0.1.0` |
| Language | Java 25 |
| Build | Gradle 9.5.0, multi-project, wrapper committed |
| Targets | SpigotMC, PaperMC and Folia on Minecraft 26.3, from one shaded jar |
| Engine artifact | `MCAchievement-<version>.jar` |
| Repository | <https://github.com/MCBelial/mcachievement> |