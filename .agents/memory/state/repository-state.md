---
name: memory-state-repository-state
description: Live state of the mcachievement repository — the stack, what is built and what is not, and the next obvious step.
---

# Repository state

Written at task 1 of the gradle scaffold, and updated in the release task once the scaffold
lands. Between those two points it is accurate as of the commit that wrote it, and the
task log in [`../tasks/gradle-scaffold.md`](../tasks/gradle-scaffold.md) is what is
current in between.

## What this repository is

`mcachievement` — a Minecraft achievement plugin for PaperMC and Folia, at
`https://github.com/MCBelial/mcachievement`. A Gradle multi-project build modelled on the
sibling repository `/workspaces/mcidentity`.

**Mode B — Consumer.** The shared instruction set is served by the
`lxagents-shared-instruction` connector over HTTP and is read, never vendored. Nothing from
`git/`, `prompts/`, or `creators/` exists in this repository.

## State at task 1

Nothing is built. The repository contained a `README.md` holding the single line
`# mcachievement`, a `.devcontainer/`, and an uncommitted `.gitignore` and
`.gitattributes`. No `settings.gradle`, no wrapper, no modules, no `AGENTS.md`, no
`.mcp.json`.

The `.gitignore` already excluded `.agents/plans/`, so working plans are untracked from the
first commit onward. Verified with `git check-ignore -v .agents/plans/tasks.md` before any
plan file was written.

## The stack, once the scaffold lands

| Layer | What it is |
|---|---|
| Java | 25, provisioned by the Foojay resolver. |
| Gradle | 9.5.0, wrapper committed, configuration cache and parallelism on. |
| Coordinates | `io.github.mcbelial`, version `0.1.0`. |
| Targets | PaperMC and Folia from one shaded engine jar. |
| Modules | `api`, `common`, `platforms:bukkit/{core,papermc,foliamc,engine}`. |
| Storage | Not chosen yet. `common` is written against an interface so the backend is a later decision. |

## Not built yet

* **Any storage backend.** `common` is written against `AchievementStore`; which backend
  fills it is undecided.
* **Any achievement content.** The modules hold contracts, not features.
* **The `wiki/` documentation tree and the rest of the instruction set.** The owner chose
  "build + placeholder sources" over the full `agents-setup`. `wiki/` does not exist.
* **A `LICENSE`.** Never invented. The owner has not supplied a type, holder, or year.
* **CI.** No `.github/` directory.

## Next obvious step

Task 2 of the gradle scaffold: write `.mcp.json` and `AGENTS.md` so the connector resolves
and the activation contract has something to route on. After that, task 3 — the Gradle
skeleton.
