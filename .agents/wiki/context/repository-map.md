---
name: agent-wiki-context-repository-map
description: Orientation for agents — where to start reading, which paths are generated, and which failures are silent.
---

# Repository map

Agent orientation only: **where to start reading**, which paths are generated, and which
failures are quiet. The facts — what the project is, how the modules fit together, the
commands, the API — live once in `wiki/`, and are linked rather than restated here. A fact
that appears on both sides goes stale on one of them.

| You need | Read |
|---|---|
| What this project is, and its current limits | [`wiki/information/overview.md`](../../../wiki/information/overview.md) |
| The module graph, scheduling, the storage boundary | [`wiki/information/architecture.md`](../../../wiki/information/architecture.md) |
| Build and test commands | [`wiki/guides/building.md`](../../../wiki/guides/building.md) |
| Running it on a server | [`wiki/guides/running-the-plugin.md`](../../../wiki/guides/running-the-plugin.md) |
| The public API | [`wiki/reference/api-surface.md`](../../../wiki/reference/api-surface.md) |
| The storage boundary test, and why it goes stale | [`wiki/guides/building.md`](../../../wiki/guides/building.md#two-silent-failures-worth-knowing-about) |
| Agent-only build and threading constraints | [`../../rules/repository.md`](../../rules/repository.md), [`../../rules/gradle-multi-project.md`](../../rules/gradle-multi-project.md), [`../../rules/async-and-threading.md`](../../rules/async-and-threading.md) |

## This repository is a consumer

The shared instruction set resolves through the `lxagents-shared-instruction` connector
registered in `.mcp.json`. Nothing from the shared set is vendored here and nothing should
be — a file readable from `agents://` must not exist here as a copy. Declared local
overrides are listed in [`../../index/root-index.md`](../../index/root-index.md); there are
currently none.

`.mcp.json` is read at **session start**. Registering a server does not reach a session
that is already running, so the tools appear natively only after a restart.

## Start reading here

Read one of these before touching anything else.

| Working on | Read first |
|---|---|
| Storage or the cache | `AchievementService`, then `common/.../cache/AchievementCache.java` |
| Scheduling or platform support | `platforms/bukkit/core/.../scheduler/PlatformScheduler.java`, then both implementations |
| The plugin lifecycle | `platforms/bukkit/engine/.../MCAchievementEnginePlugin.java` |
| Anything a third-party plugin calls | `MCAchievementProvider` in `api/` |
| The build | `settings.gradle`, then the root `build.gradle` |

## Generated paths — leave these alone

* `build/`, `.gradle/` at the root and in every module.
* `**/build/`, `**/out/` — note that `out/` holds the ShadowJars worth keeping; the ignore
  rules deliberately do not exclude the ones you want.
* `.agents/plans/` — untracked working plans, excluded by `.gitignore`. Never staged.

## Traps specific to working in this repository

These are for an agent, not for a human contributor, which is why they are not in `wiki/`.
They fail **silently** — a green build is not evidence that they are fine.

* **A module without a `build.gradle` is skipped, not rejected.** The root `subprojects`
  block early-returns when the file is absent, which is how the `platforms/` and
  `platforms/bukkit/` containers stay out of the build. The same guard decides who
  publishes. A new module missing its build file exists on disk, is listed in
  `settings.gradle`, and contributes nothing. Check with `./gradlew projects`.
* **A `NO-SOURCE` compile proves nothing.** A module with no sources yet compiles
  successfully against an unresolvable dependency, because there is nothing to resolve it
  for. Verify a dependency resolves with
  `./gradlew :module:dependencies --configuration compileClasspath`.
* **`compileOnly` does not reach the test classpath.** Platform modules re-add
  `testImplementation project(':platforms:bukkit:core')` and a matching test-scoped server
  API for exactly this reason.
* **`--rerun-tasks` masks up-to-date problems.** The boundary-test trap above is invisible
  under that flag; run the plain command when checking it.
* **`git stash apply` can fail with "Cherry-pick currently in progress"** while no
  `.git/CHERRY_PICK_HEAD` or `.git/rebase-*` exists. A stale `.git/sequencer` is enough.
  `git cherry-pick --quit` clears it, and it is state-only — no tree or history change.
  Never delete `.git/sequencer` by hand.
* **Publishing credentials come from the environment**, `GITHUB_ACTOR` and `GITHUB_TOKEN`.
  They are never in the repository, and a publication without them fails rather than
  publishing anonymously.
* **`gh` is not installed in the Codespace, and the only credential in the environment is
  the Codespaces token.** Push and the REST API both work with it — it carries admin on
  this repository — but anything that shells out to `gh` does not. Use `curl` against
  `GITHUB_API_URL`.

## Current state

What is built and what is not, right now:
[`../../memory/state/repository-state.md`](../../memory/state/repository-state.md). The
task-by-task history of the scaffold is
[`../../memory/tasks/gradle-scaffold.md`](../../memory/tasks/gradle-scaffold.md).