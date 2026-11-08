---
name: memory-state-repository-state
description: Live state of the mcachievement repository — the stack, what is built and what is not, and the next obvious step.
---

# Repository state

Rewritten at the release task of [`../tasks/modernize-plugin.md`](../tasks/modernize-plugin.md)
(0.2.0). Accurate as of the commit that wrote it; that task log is what is current in between.

## What this repository is

`mcachievement` — a Minecraft achievement plugin for SpigotMC, PaperMC and Folia, at
`https://github.com/MCBelial/mcachievement`, laid out like MCAgents and the rest of the
plugin family.

**Consumer.** The shared instruction set is served by the connector and read, never
vendored; when it fails to connect, the project copy is used.

## The stack, as built

| Layer | What it is |
|---|---|
| Java | 25, toolchain set by the MCEngine convention plugin, provisioned by Foojay. |
| Gradle | 9.5.0 wrapper; root build applies `io.github.mcengine.build-logic` 0.1.0. |
| Coordinates | `io.github.mcbelial`, version `0.2.0`. |
| Targets | SpigotMC, PaperMC and Folia on Minecraft 26.3, from one shaded engine jar. |
| Modules | `api`, `tools`, `common`, `bukkit`, `platforms:{spigotmc,papermc,foliamc,engine}`. |
| Published | `mcachievement-api`, `-common`, `-bukkit`, `-tools` to GitHub Packages, by CI. |
| Storage | SQLite (default) or memory, keyed by `(account_type, account_uuid, achievement_id)`. |
| Accounts | MCIdentity soft dependency: identity when bound, player otherwise. |
| AI | MCAgents soft dependency: three tools in category `achievement`. |
| CI | `publish.yml` / `release.yml` calling MCEngine/actions; ships on a `release/{version}` merge. |

## Not built yet

* **Gameplay awards.** No listener awards an achievement on its own.
* **Commands.** None.
* **MySQL, PostgreSQL, central-server storage.**
* **A `LICENSE`.** Never invented. The owner has not supplied a type, holder, or year.

## Next obvious step

Gameplay triggers for the config-defined achievements, and a `/achievements` command.
