---
name: 0007 Shared Code from MCLibs
description: MCAchievement uses the MCLibs server plugin for account keys, the accounts table and the agent contract, keeps no copies, and has one entry point.
tags:
  - agents/decision
date: 2026-12-22
status: accepted
related:
  - "[[repository-rules]]"
  - "[[0006-engine-compiles-against-folia-api-only]]"
---

# 0007 Shared Code from MCLibs

## Context

MCAchievement carried its own copies of code every MCEngine family plugin needs: the account key, the shared `accounts` statement, and a mirror of the MCAgents tool interface with a reflective adapter. It also carried a scheduler per server that nothing used, which was the only reason for an entry point per server.

## Decision

Depend on the MCLibs plugin at runtime (`depend` in `plugin.yml`) and compile against its published `plugin-libs-*` libraries as `compileOnly`. MCAgents stays a `softdepend`: it implements the MCLibs `AgentService` and registers it with Bukkit's services manager, and MCAchievement looks it up there. One class, `MCAchievementPlugin` in `bukkit`, is the entry point on every server. This supersedes [[0006-engine-compiles-against-folia-api-only]]: the engine has no code to compile.

## Consequences

- A change to the agent contract fails the build instead of failing at runtime.
- MCAchievement needs MCLibs 0.1.0 or newer on the server. The AI tools need MCAgents 7.0.0 or newer.
- A plugin built against `mcachievement-api` also needs `io.github.mcengine:plugin-libs-api`, because `Account` comes from it.
- The layout of `accounts` is checked in MCLibs, not here.
- A feature that needs a scheduler uses the one in MCLibs.
- The libraries resolve from GitHub Packages, so a build needs `GITHUB_ACTOR` and `GITHUB_TOKEN`.

## Evidence

- `build.gradle`, `platforms/engine/src/main/resources/plugin.yml`, [[2026-12-22-optimize-plugin]]
