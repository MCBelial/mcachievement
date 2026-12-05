---
name: 2026-10-02 Gradle Scaffold
description: Task record for scaffolding mcachievement, the shared instruction set and the six-module Gradle build.
tags:
  - agents/history
  - area/gradle
date: 2026-10-02
---

# 2026-10-02 Gradle Scaffold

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
| 1 | Task record | Create this record before any of the work exists | mcachievement | `chore/gradle-scaffold-plan` | `.agents/memory/tasks/gradle-scaffold.md`, `.agents/index/memory-index.md` || #1 |
| 2 | Agent instruction set | Wire the connector and the activation contract | mcachievement | `chore/agent-instruction-set` | `.mcp.json`, `AGENTS.md`, `.agents/index/*`, `.agents/wiki/context/repository-map.md` || #2 |
| 3 | Gradle multi-project skeleton | Build files for all six modules | mcachievement | `build/gradle-multi-project` | `settings.gradle`, `build.gradle`, `gradle.properties`, `gradle/libs.versions.toml`, wrapper, six module `build.gradle` || #3 |
| 4 | API and common contracts | Pure-Java contracts and the RAM-cached async data layer | mcachievement | `feat/api-common-contracts` | `api/src/main/java/**`, `common/src/main/java/**` || #4 |
| 5 | Bukkit platform modules | Shared core, Paper, Folia, and the universal engine jar | mcachievement | `feat/bukkit-platform-modules` | `platforms/bukkit/{core,papermc,foliamc,engine}/src/**` || #5 |
| 6 | Architecture boundary test | Enforce the storage boundary in the build graph | mcachievement | `test/architecture-boundary` | `common/src/test/java/**`, `common/build.gradle` || #6 |
| 7 | Human documentation | Write `README.md` and the `wiki/` tree | mcachievement | `docs/project-wiki` | `README.md`, `wiki/{information,guides,reference}/**`, `.agents/index/project-wiki-index.md` || #7 |
| 8 | Release | Verify, log, close the record, push the stack | mcachievement | `chore/gradle-scaffold-release` | `wiki/logs/0/1/0/CHANGELOG.md`, `.agents/index/logs-index.md`, this record || #8 |

## Decisions

Recorded here because a later session would otherwise re-litigate them.

* **Coordinates.** `io.github.mcbelial`, org `MCBelial`, repository `mcachievement` —
  derived from the git remote, not chosen.
* **Version `0.1.0`.** The repository had no version. Approved with the plan; a later
  change needs fresh approval per `rules/versioning.md`. The same approval covers the
  `wiki/logs/0/1/0/` directory, which is a version claim in its own right — it is created
  once, in task 8, for that version and not for any later one.
* **Java 25 and Gradle 9.5.0**, copied from the sibling `mcidentity` rather than
  regenerated, so the two repositories build identically.
* **PaperMC and Folia only.** A `spigotmc` module was considered and declined.
* **`platforms/bukkit/core` compiles against `paper-api`.** The Spigot API was the
  obvious choice — the API both Paper and Folia provide — and it cannot be used, because
  every user-facing string in that module must be a `Component.translatable()` and
  Adventure is not in the Spigot API. Paper satisfies it, and is safe on both targets
  because `folia-api` is a superset of `paper-api`. It is also a pinned release rather than
  a rotating snapshot. **This supersedes the earlier "compiles against the Spigot API"
  decision**; the switch is `build(gradle): compile bukkit core against the Paper API`.
  `platforms:bukkit/engine` still compiles against the Folia API only.
* **No `LICENSE`.** A license type, holder, and year are legal statements and are never
  invented. The owner has not supplied one.
* **Push, pull request, and merge are authorized.** The owner granted all three explicitly
  after tasks 1 through 6 landed locally, with the instruction to merge the stack in order
  using rebase. This supersedes the earlier "every task lands locally" decision.
* **`gh` is not installed in the Codespace.** The only credential in the environment is the
  Codespaces token, which does carry `admin` on this repository, so `git push` and the REST
  API work. Pull requests are therefore created with `curl` against `GITHUB_API_URL`.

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

### Task 3 — `build/gradle-multi-project`

Scaffolded the six-module build. The wrapper, `gradlew`, and `gradlew.bat` were copied from
the sibling `mcidentity` rather than regenerated, so the two repositories build identically:
Gradle 9.5.0, Java 25 toolchain, configuration cache and parallelism on. The foojay
resolver provisions the JDK the toolchain asks for, which is why no JDK is vendored.

`settings.gradle` holds six `include` statements and no build file for `platforms` or
`platforms/bukkit` — those are container projects Gradle creates implicitly, and the root
`subprojects` guard skips them. **A module without a `build.gradle` is skipped silently,
not rejected**, so `./gradlew projects` is how a new module is confirmed to have registered.

The root `build.gradle` holds the guard, the toolchain, the publishing gate, and `clean`.
The gate is a plain `return` on the project name: only `api`, `common`, and
`platforms:bukkit:core` reach GitHub Packages. `artifactId = "${rootProject.name}-${project.name}"`
is load-bearing — without it all three would publish a colliding `io.github.mcbelial:api`.
Credentials come only from `GITHUB_ACTOR` and `GITHUB_TOKEN`; nothing is hardcoded.

`gradle/libs.versions.toml` is the single place a third-party version is pinned, and every
version in it was checked against the live repository before being written down. The
sibling scoping follows [`rules/gradle-multi-project.md`](../../rules/gradle-multi-project.md):
`core` is the one module that re-exposes `api` and `common` with `api` scoping, and every
server platform API is `compileOnly` because the running server provides it.

`.gitignore` and `.gitattributes` landed with this task. The `.gitignore` already excluded
`.agents/plans/`, which is what keeps the working plan out of history.

**Carried on this branch, not by it:** `b783741`, the owner's own `.devcontainer` change,
sits between task 3 and task 4. So this branch no longer points at task 3 alone.

**Depends on:** task 4 may start.

### Task 4 — `feat/api-common-contracts`

Wrote the contracts and the data layer. `api` is contracts only — `MCAchievementProvider`,
the `Achievement` and `AchievementProgress` records, the `AchievementCategory` enum, the
`AchievementRegistry` interface, and the `AchievementStore` abstract class. Nothing in the
module runs, schedules, or loads, so importing it can never start something as a side
effect, and every operation that could touch storage returns a `CompletableFuture`.

`common` is the RAM-first layer over that contract. `AchievementCache` loads through and
publishes the **in-flight future** rather than the value, so N concurrent readers of a cold
key produce one load rather than N. `CachedAchievementRegistry` guards its load with a
compare-and-set so the same property holds across threads — Folia runs regions in parallel,
which is why every shared structure here is concurrent. `AchievementService` is the
`MCAchievementProvider` implementation: it updates the cache before it touches storage, so a
player sees an unlock on the next read while the write is still in flight, and the returned
future completes when the write is durable. `AsyncExecutor` owns the one shared daemon
pool. `storage/` holds `InMemoryAchievementStore`, `SqlAchievementStore`, and
`StorageException`.

These are real minimal implementations rather than `// TODO` stubs — enough that every
module compiles and the dependency directions are provable, not enough to pretend the
storage backend is settled. Which backend actually fills `AchievementStore` is still an open
decision; `SqlAchievementStore` is written against the interface so that stays reversible.

**Depends on:** task 5 may start. `platforms:bukkit:core` is the next module and is the
one that re-exposes everything written here.

### Task 5 — `feat/bukkit-platform-modules`

Wrote the four platform modules. `platforms/bukkit/core` holds `PlatformScheduler` — five
methods, `runForEntity` / `runAtLocation` / `runGlobal` / `runAsync` /
`runAsyncAtFixedRate` — plus `PlatformTask`, the `Schedulers` static access point, and
`TranslatableText`. `papermc` supplies `PaperPlatformScheduler`, `foliamc` supplies
`FoliaPlatformScheduler` wiring the entity, region, global, and async schedulers, and
`engine` supplies `MCAchievementEnginePlugin` with `detectPlatform()` and the single
`plugin.yml`.

**The region, entity, and global distinction is the point of this task.** Folia partitions
the world into independently ticking regions, so "run this on the thread that owns the
data" is three different answers depending on whether the data is attached to an entity, to
a coordinate, or to nothing at all. `mcidentity` has only entity and async; the shared
documentation in both repositories describes all three while its implementation wires two,
and closing that gap is what task 5 is for.

**Verified, not assumed.** `paper-api` and `folia-api` at the pinned versions expose a
byte-identical scheduler surface — `Entity.getScheduler()`, `Server#getRegionScheduler()`,
`getGlobalRegionScheduler()`, and `getAsyncScheduler()`, all in
`io.papermc.paper.threadedregions.scheduler` — so Paper has backported Folia's schedulers.
`PaperPlatformScheduler` therefore uses them rather than the classic `BukkitScheduler`,
because `BukkitScheduler.runTask` throws when called off the main thread and hopping back
from `runAsync` is the pattern this plugin depends on. The two implementations are
currently identical for that reason, and that is stated in their javadoc so a later reader
does not take it for an oversight. They are still two classes: they compile against
different artifacts, and they are where the platforms will diverge when they do.

`api-version` is `'26.1.2'`, read out of the paper-api artifact's own `apiVersioning.json`
rather than guessed from a Minecraft release name. The jar reports `api-version: '26.1.2'`.

**One class added to `common`:** `AchievementStorage`, a factory placed deliberately outside
the `common.storage` package. The engine has to open a store, and naming `InMemoryAchievementStore`
directly would have made the storage layer reachable from platform modules — which is the
boundary task 6 tests. `Backend` currently has one constant, because `SqlAchievementStore`
compiles but no SQL dialect or driver has been chosen, and advertising the choice before it
was made would be worse than omitting it. `parse` accepts any capitalisation and names the
legal values in the failure, because a value typed into a config file is not a place to be
strict.

The shaded jar holds exactly one `plugin.yml` (`unzip -l | grep -c` prints `1`) with both
schedulers bundled, so the runtime platform choice needs no second download.

**Depends on:** task 6 can start. The boundary test reads these four modules' sources.

### Task 6 — `test/architecture-boundary`

`ArchitectureBoundaryTest` reads the four platform modules' sources and fails the build
when one of them names a storage internal — `InMemoryAchievementStore`,
`SqlAchievementStore`, `StorageException`, or anything in the `common.storage` package.
The facade, `AchievementStorage`, is the only sanctioned way in. Java cannot say "public
within this Gradle project", so the rule is a test or it is nothing; a file path and line
number are named in the failure, so the fix is visible without re-running anything.

`common/build.gradle` declares the platform source trees as `inputs.files(...)` on the
`test` task. **Proven necessary, not asserted.** With a real violation — the engine naming
`InMemoryAchievementStore` — and the declaration removed, a plain `./gradlew :common:test`
printed `> Task :common:test UP-TO-DATE` and `BUILD SUCCESSFUL`. The violation sat in the
tree and the test never ran. With the declaration restored, the same tree and the same
command failed. `--rerun-tasks` also masks it, which is why the check was run without flags.

Two tests exist because of a failure mode in this one. `everyPlatformModuleIsCovered` fails
when a module has a `build.gradle` but no row in `PLATFORM_SOURCE_ROOTS`, and
`everyDeclaredRootExists` fails when a declared row points nowhere. Either way the boundary
test reads nothing and passes by reading nothing, which is indistinguishable from a clean
build. Verified by adding a `platforms/bukkit/probe` module: uncovered, the coverage test
failed; with a row added, the boundary test then caught the violation inside it.

The fourth test guards the rule against being widened until obeying it is impossible. It
first asserted that `AchievementStorage`'s own source does not match the forbidden pattern,
which failed — correctly, since constructing the backends is that class's entire job. The
test now asserts the direction that matters: that a platform module importing or calling
the facade does *not* match.

**Depends on:** task 7 can start.

### Task 7 — `docs/project-wiki`

Wrote the human documentation tree, which did not exist until now. Five pages, all built
from facts already verified in this repository rather than from intention:

`information/overview.md` states what the project is and, at length, what it does *not* do
— no content, no persistent storage, no commands, no CI, no license. That list is the most
useful thing in the tree, because every one of those reads as a bug from the outside.
`information/architecture.md` covers the six modules, the one-way dependency graph, the two
server artifacts and why the Spigot API is absent, the five scheduler methods and why Paper
uses its own region-aware schedulers, the storage boundary and its four tests, and the
universal jar. `guides/building.md` and `guides/running-the-plugin.md` are task-oriented,
and `reference/api-surface.md` documents the provider, the model records, and the
translation-key convention.

`README.md` stays an overview. It points into `wiki/` and adds nothing the wiki does not
already say — the boundary is that detail belongs in one place, and that place is the wiki.

**The agent page was rewritten, not just linked.** `.agents/wiki/context/repository-map.md`
had grown into the place the facts lived, because there was nowhere else to put them. Now
that `wiki/` exists, the two trees must not mirror: the module layout, the build command
table, and the "not built yet" list were removed from the agent page and replaced with
links. What stayed is genuinely agent-only — the consumer-mode bootstrap, the generated
paths to leave alone, and the traps a human contributor does not hit, such as a `NO-SOURCE`
compile proving nothing and `git cherry-pick --quit` for a stale `.git/sequencer`.

**An index row for a file that does not exist is still a failure.** `project-wiki-index.md`
was written with a row for `wiki/logs/0/1/0/CHANGELOG.md`, which task 8 creates. That is the
exact defect task 2 avoided when it left the wiki index out entirely, and it was removed
before the commit. The logs row arrives with the file.

**Depends on:** task 8 can start.

### Task 8 — `chore/gradle-scaffold-release`

Ran the full verification suite, all of it green: `./gradlew build`,
`:platforms:bukkit:engine:shadowJar`, `unzip -l … | grep -c plugin.yml` printing `1`, and
`./gradlew projects` listing all six modules. Plus the instruction-set checks — no
`INDEX.md` anywhere, `.agents/plans/` still ignored, and no session identifier in any
commit message.

**One documentation error, caught here and corrected here rather than amended away.** Task
7 named the artifact `MCAchievement.jar`. The real file is `MCAchievement-0.1.0.jar` —
Gradle appends the version to `archivesName`. Every reference now reads
`MCAchievement-<version>.jar`, and the two `unzip` commands use a glob so they are still
copy-pasteable. The correction is committed here rather than amended into task 7 because the
release task is where verification found it, and a commit that quietly rewrites the branch
below it is a worse record than one that says what was wrong and when it was noticed.

`wiki/logs/0/1/0/CHANGELOG.md` and `.agents/index/logs-index.md` land together with their
rows in `project-wiki-index.md` and the root index, which is the first time the logs tree
exists. Task 7 deliberately left the logs row out rather than point at a file that was not
there yet.

**Depends on:** nothing. This closes the scaffold.
