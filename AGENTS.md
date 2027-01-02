---
name: Agent Entry File
description: Entry point for AI agents working in mcachievement. Summarizes the repository and links to detailed docs, skills, current state, and history.
tags:
  - agents/entry
updated: 2026-12-24
---

# Agent Entry File

> [!info] Audience
> This file and everything under `.agents/` are written for AI agents working in this repository. Human-facing documentation lives in `README.md` and `wiki/`.

`mcachievement` builds MCAchievement, an achievement plugin for SpigotMC, PaperMC and Folia, shipped as one shaded server jar. Operators and AI agents create achievements at run time, game events count towards them, rewards are calls of tools of other plugins, and progress is stored per account and realm in SQLite or on the MCEngine central server, and MCAgents agents can manage achievements through AI tools.

## Tech Stack

- Java 25 toolchain, Gradle wrapper, the `io.github.mcengine.build-logic` convention plugin, which also shades the server jar.
- Server API 26.4: `spigot-api` for `bukkit`.
- Storage: SQLite through `sqlite-jdbc`, provided by MCLibs, or the central server through the MCLibs `CentralHttpClient`.
- JUnit tests in `common`, `tools` and `bukkit`.

## Repository Map

| Path | Purpose |
|------|---------|
| `api/` | Contracts only. |
| `common/` | `MCAchievementProvider` (the one API file), awards, cache and storage. |
| `tools/` | MCAgents AI tools, pure Java. |
| `bukkit/` | The plugin on every server: entry point, command, listeners, what the AI tools need. Holds `plugin.yml`, and builds the server jar. |
| `skills/` | Skills for developers of other plugins, published on the website. |
| `.github/workflows/` | `publish.yml` and `release.yml`. |
| `wiki/`, `README.md` | Human documentation and release changelogs. |

## Key Boundaries

- `MCAchievementProvider` is the whole API and only delegates: [Decision 0008](.agents/decisions/0008-one-api-file.md).
- `MCAchievementPlugin` holds only what the server calls and hands it to `MCAchievementLifecycle`. Put API in `MCAchievementProvider`, never in the plugin class.
- Module contents, verification and version carriers: [Repository Rules](.agents/architecture/repository-rules.md).
- Module scoping, publishing and shading: [Gradle Multi-Project Rules](.agents/gradle/gradle-multi-project.md).
- Never block the game thread: [Async and Threading](.agents/concurrency/async-and-threading.md).
- `AchievementAwards` writes every unlock to the log of MCLibs. A new function that changes progress writes its own entry.

## External Integrations

- MCLibs (required) provides the account key, the shared `accounts` table and the agent contract: [Decision 0007](.agents/decisions/0007-shared-code-from-mclibs.md).
- MCAgents (optional) receives the `tools` module through the MCLibs `AgentService`; MCMultiverse and MCRealm share the `accounts` table and are soft dependencies: [Repository Rules](.agents/architecture/repository-rules.md), [Decision 0005](.agents/decisions/0005-player-accounts-in-shared-accounts-table.md).
- The central server (`MCEngine/server-axum`, 1.0.0 or newer) as an alternative store, under `/api/mcachievement`: [Decision 0009](.agents/decisions/0009-central-server-storage.md).
- MCEngine shared workflows and the `io.github.mcengine.build-logic` Gradle plugin: [Gradle Multi-Project Rules](.agents/gradle/gradle-multi-project.md), [Release Workflows](.agents/ci/release-workflows.md).

## Documentation

- [Repository Map](.agents/architecture/repository-map.md): where to start reading, generated paths, silent traps
- [Repository Rules](.agents/architecture/repository-rules.md): module rules, verification, version carriers
- [Async and Threading](.agents/concurrency/async-and-threading.md): futures and Folia schedulers
- [Gradle Multi-Project Rules](.agents/gradle/gradle-multi-project.md): convention plugin, scoping, shading
- [Release Workflows](.agents/ci/release-workflows.md): Publish and Release workflows

## Skills

For changing this repository:

- [Add a Provider Function](.agents/skills/add-provider-function/SKILL.md): new function of the API
- [Build and Test mcachievement](.agents/skills/build-and-test/SKILL.md): after any code or build change
- [Add a Gradle Module](.agents/skills/add-gradle-module/SKILL.md): new module in the build
- [Add a Storage Backend](.agents/skills/add-storage-backend/SKILL.md): new storage backend
- [Add an AI Tool](.agents/skills/add-ai-tool/SKILL.md): new MCAgents tool
- [Release a Version](.agents/skills/release-a-version/SKILL.md): cut a `release/{version}` branch
- [Maintain Agent Docs](.agents/skills/maintain-agent-docs/SKILL.md): keep these docs current

For using the plugin from another one (published, public contract only):

- [mcachievement-list-achievements](skills/mcachievement-list-achievements/SKILL.md): read the definitions
- [mcachievement-read-progress](skills/mcachievement-read-progress/SKILL.md): unlocked and score
- [mcachievement-award-achievement](skills/mcachievement-award-achievement/SKILL.md): unlock one
- [mcachievement-count-progress](skills/mcachievement-count-progress/SKILL.md): report events
- [mcachievement-define-achievement](skills/mcachievement-define-achievement/SKILL.md): bring your own
- [mcachievement-unload-account](skills/mcachievement-unload-account/SKILL.md): free an account of your own

## State and History

- [Project Status](.agents/state/project-status.md): current state of the repository
- [Open Work](.agents/state/open-work.md): in-progress and planned work
- [Known Issues](.agents/state/known-issues.md): known bugs and limitations
- [History Index](.agents/history/history-index.md): chronological record of changes
- [Decisions Index](.agents/decisions/decisions-index.md): significant technical decisions

## Working Rules

- Before starting a task, read Project Status and Open Work.
- After changing the repository, update the affected `.agents/` files and add a history entry, as described in [Maintain Agent Docs](.agents/skills/maintain-agent-docs/SKILL.md).
