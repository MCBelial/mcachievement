---
name: memory-tasks-gradle-scaffold
description: Task record for scaffolding mcachievement — the shared instruction set and the six-module Gradle build.
---

# Task record — gradle scaffold

The durable record for this piece of work. Written before any of it exists, so a reviewer
checks the plan against the diff rather than inferring one from the other. Each task
appends its own entry in the same commit as its work.

**Goal.** Turn an empty repository into a Minecraft achievement plugin project that an
agent can work in: the shared instruction set resolved over its MCP connector, and a
Gradle multi-project build that compiles on PaperMC and Folia.

**Mode.** B — Consumer. The shared set is served by the `lxagents-shared-instruction`
connector and is never vendored into this repository.

## Tasks

| # | Title | Scope (one line) | Repository | Branch | Files / areas | PR |
|---|---|---|---|---|---|---|
| 1 | Task record | Create this record before any of the work exists | mcachievement | `chore/gradle-scaffold-plan` | `.agents/memory/tasks/gradle-scaffold.md`, `.agents/index/memory-index.md` | |
| 2 | Agent instruction set | Wire the connector and the activation contract | mcachievement | `chore/agent-instruction-set` | `.mcp.json`, `AGENTS.md`, `.agents/index/*`, `.agents/wiki/context/repository-map.md` | |
| 3 | Gradle multi-project skeleton | Build files for all six modules | mcachievement | `build/gradle-multi-project` | `settings.gradle`, `build.gradle`, `gradle.properties`, `gradle/libs.versions.toml`, wrapper, six module `build.gradle` | |
| 4 | API and common contracts | Pure-Java contracts and the RAM-cached async data layer | mcachievement | `feat/api-common-contracts` | `api/src/main/java/**`, `common/src/main/java/**` | |
| 5 | Bukkit platform modules | Shared core, Paper, Folia, and the universal engine jar | mcachievement | `feat/bukkit-platform-modules` | `platforms/bukkit/{core,papermc,foliamc,engine}/src/**` | |
| 6 | Architecture boundary test | Enforce the storage boundary in the build graph | mcachievement | `test/architecture-boundary` | `common/src/test/java/**`, `common/build.gradle` | |
| 7 | Release | Verify, log, and close the record | mcachievement | `chore/gradle-scaffold-release` | `wiki/logs/0/1/0/CHANGELOG.md`, this record | |

## Decisions

Recorded here because a later session would otherwise re-litigate them.

* **Coordinates.** `io.github.mcbelial`, org `MCBelial`, repository `mcachievement` —
  derived from the git remote, not chosen.
* **Version `0.1.0`.** The repository had no version. Approved with the plan; a later
  change needs fresh approval per `rules/versioning.md`.
* **Java 25 and Gradle 9.5.0**, copied from the sibling `mcidentity` rather than
  regenerated, so the two repositories build identically.
* **PaperMC and Folia only.** A `spigotmc` module was considered and declined.
* **`platforms/bukkit/core` compiles against the Spigot API** — the API Paper and Folia
  both provide, so the code runs on both. It is a rotating snapshot; the fallback is
  `paper-api`, which is a superset of what `core` uses.
* **No `LICENSE`.** A license type, holder, and year are legal statements and are never
  invented. The owner has not supplied one.
* **No push, no pull request, no merge.** Every task lands locally. Those are separate
  gates the owner has not given.

## Task log

### Task 1 — `chore/gradle-scaffold-plan`

Opened the record. Nothing else is written: tasks 2 through 7 have no entry until the work
underneath them exists, so a reviewer can check each claim against the commit that carries
it. The next task depends on this file and on `.agents/index/memory-index.md` — task 2
builds `AGENTS.md` and the root index around them, so the two must be registered before
`root-index.md` can point at them.

### Task 2 — `chore/agent-instruction-set`

Wired the connector and the activation contract. `.mcp.json` registers
`lxagents-shared-instruction` over HTTP — the modern transport; the old `"type": "sse"`
registration returns 404 and reads no tools, which looks like an unreachable server rather
than a stale registration.

`AGENTS.md` carries the bootstrap block verbatim, the auto-activation contract with all
three permission gates inline, the Shared instruction tools block stamped at set version
3.4.0, the reading order, the routing protocol, the iron rule, the placement mandate, the
discovery-protocol block, the version rule, and the no-session-links line. No rule bodies —
`AGENTS.md` links, it does not teach.

Three local rule files back the rows the declaration block adds below the shared five:
`repository.md` for the module boundaries and build commands, `gradle-multi-project.md` for
the build constraints, and `async-and-threading.md` for the `CompletableFuture` and Folia
rules. They are local because each is true only of this repository.

**Left out deliberately:** `wiki/`, `project-wiki-index.md`, and `logs-index.md`. The human
documentation tree does not exist, and an index pointing at a folder that is not there is
the exact failure the iron rule warns about. The root index says so in one line instead of
carrying an empty row.

**Depends on:** nothing further. Task 3 can start.

**Note for the next session:** registering a server does not reach a session that is
already running. `.mcp.json` is read at session start, so these tools only appear natively
after a restart. Until then the set is reachable over its HTTP transport.
