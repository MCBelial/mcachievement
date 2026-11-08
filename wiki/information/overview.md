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
* Loads achievement definitions once into a registry, and player progress through a RAM
  cache that loads through to storage asynchronously.
* Keeps every shared structure concurrent, because Folia ticks regions in parallel.

## What is not built yet

These are deliberate and are not bugs:

* **No persistent storage.** The in-memory backend is the only one the
  `AchievementStorage` facade currently offers. `SqlAchievementStore` compiles against the
  `AchievementStore` contract, but no SQL dialect or driver has been chosen, so the facade
  does not advertise it yet.
* **No achievement content.** The modules hold contracts, not features. Nothing is awarded
  by gameplay events.
* **No commands, permissions, or configuration file.** Not designed yet.
* **No CI.** There is no `.github/` directory.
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