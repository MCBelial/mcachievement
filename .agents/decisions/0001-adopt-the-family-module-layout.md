---
name: 0001 Adopt the Plugin Family Module Layout
description: The build uses the api, common, tools, bukkit and platforms module layout and the MCEngine convention plugin.
tags:
  - agents/decision
date: 2026-11-08
status: accepted
related:
  - "[[gradle-multi-project]]"
  - "[[repository-rules]]"
---

# 0001 Adopt the Plugin Family Module Layout

## Context

MCAchievement had to build, ship and integrate the same way the other plugins of its family do.

## Decision

Use the modules `api`, `common`, `tools`, `bukkit` and `platforms/{spigotmc,papermc,foliamc,engine}`, apply `io.github.mcengine.build-logic` from the root `build.gradle`, and ship one shaded engine jar.

## Consequences

The owner requested this layout on 2026-11-08. The root build carries no `subprojects {}` block, and shared build logic changes in the plugin, not here.

## Evidence

- [[2026-11-08-modernize-plugin]]
- [[gradle-multi-project]]
