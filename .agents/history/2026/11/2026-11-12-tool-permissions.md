---
name: 2026-11-12 Tool Permissions
description: Task record for giving every MCAchievement AI tool a permission node that MCAgents 6.9.0 filters a player's tool list by, released as 0.3.0.
tags:
  - agents/history
  - area/tools
date: 2026-11-12
---

# 2026-11-12 Tool Permissions

**Status:** done

*Opened on project version 0.2.0; closed on 0.3.0.*

## Goal

A player never spends tokens on MCAchievement tool definitions they cannot use. MCAgents 6.9.0
offers a player only the tools they are OP for or hold the node of, and checks the node
again when a tool runs; this plugin names the node of each of its tools.

## Objective

* `PluginTool#getPermission()` exists, defaulting to `mcbelial.mcachievement.tool.<tool_name>`, and the
  MCAgents adapter answers `getPermission` with it.
* Tools that already guard their action with a node return that node instead.
* Every node is declared in the engine, spigotmc, papermc and foliamc `plugin.yml`.
* Older MCAgents versions keep working: they never ask for the node.
* `./gradlew build` passes; Publish and Release are green on 0.3.0.

## Nodes

| Tool | Node | Default |
|---|---|---|
| `achievement_list` | `mcbelial.mcachievement.tool.achievement_list` | `true` |
| `achievement_get_my_progress` | `mcbelial.mcachievement.tool.achievement_get_my_progress` | `true` |
| `achievement_award` | `mcbelial.mcachievement.agent.award` | `op` |

## Decisions taken while the owner was away

| Question | Choice |
|---|---|
| Node names | `mcbelial.mcachievement.tool.<tool_name>` for tools every player may use; an existing node for a tool that already had one. |
| Version | `0.3.0`: new nodes and a new default method, nothing breaks. |

## Tasks

| # | Title | Branch | PR |
|---|---|---|---|
| 1 | Record the plan | `plan/tool-permissions` | #17 |
| 2 | Name a permission node for every tool | `feat/tool-permissions` | #18 |
| 3 | Release 0.3.0 | `release/0.3.0` | #19 |

## Progress

### Task 1 — plan/tool-permissions

Record opened. Nothing built yet.

### Task 2 — feat/tool-permissions

* `PluginTool#getPermission()` defaults to `mcbelial.mcachievement.tool.<tool_name>`; the MCAgents adapter
  answers `getPermission` with it.
* `achievement_award` returns `mcbelial.mcachievement.agent.award`, which it already required.
* All four `plugin.yml` declare the nodes in the table above.
* `wiki/reference/ai-tools.md` documents the nodes.

### Task 3 — release/0.3.0

`project-version` 0.3.0, `wiki/logs/0/3/0/CHANGELOG.md`, record closed.
