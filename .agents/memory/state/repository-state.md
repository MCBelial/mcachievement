---
name: memory-state-repository-state
description: Live state of the mcachievement repository — the stack, what is built and what is not, and the next obvious step.
---

# Repository state

Written at task 1 of the gradle scaffold and rewritten at the documentation task. It is
accurate as of the commit that wrote it; the task log in
[`../tasks/gradle-scaffold.md`](../tasks/gradle-scaffold.md) is what is current in between.

## What this repository is

`mcachievement` — a Minecraft achievement plugin for PaperMC and Folia, at
`https://github.com/MCBelial/mcachievement`. A Gradle multi-project build modelled on the
sibling repository `/workspaces/mcidentity`.

**Mode B — Consumer.** The shared instruction set is served by the
`lxagents-shared-instruction` connector over HTTP and is read, never vendored. Nothing from
`git/`, `prompts/`, or `creators/` exists in this repository.

## The stack, as built

| Layer | What it is |
|---|---|
| Java | 25, provisioned by the Foojay resolver; set by the MCEngine convention plugin. |
| Gradle | 9.5.0, wrapper committed, configuration cache and parallelism on; root build applies `io.github.mcengine.build-logic` 0.1.0. |
| Coordinates | `io.github.mcbelial`, version `0.1.0`. |
| Targets | SpigotMC, PaperMC and Folia on Minecraft 26.3, from one shaded engine jar. |
| Modules | `api`, `common`, `bukkit`, `platforms:{spigotmc,papermc,foliamc,engine}`. |
| Server APIs | `spigot-api` for `bukkit` and `spigotmc`; `paper-api` for `papermc`; `folia-api` for `foliamc` and `engine`. |
| Storage | Not chosen. `common` is written against `AchievementStore`, and the engine opens the in-memory backend through `AchievementStorage`. |
| Docs | `wiki/` exists — overview, architecture, two guides, one reference page. |

## Not built yet

* **Any persistent storage backend.** `SqlAchievementStore` compiles against the contract,
  but no SQL dialect or driver has been chosen, so the `AchievementStorage` facade does not
  advertise it and only `MEMORY` is offered.
* **Any achievement content.** The modules hold contracts, not features.
* **Commands, permissions, and a configuration file.** Not designed yet.
* **`wiki/logs/`.** Created by the release task, with a `logs-index.md` and its row in
  `project-wiki-index.md`.
* **A `LICENSE`.** Never invented. The owner has not supplied a type, holder, or year.
* **CI.** No `.github/` directory.

## Tooling in this Codespace

`gh` is not installed. The only credential in the environment is the Codespaces token, and
it does carry `admin` on this repository, so `git push` and the GitHub REST API both work.
Anything that shells out to `gh` does not. `curl` plus `GITHUB_API_URL` covers pull request
creation and merging.

## Next obvious step

The release task: run the verification suite, write `wiki/logs/0/1/0/CHANGELOG.md`, close
the task record with the pull request numbers, and push the stack.
