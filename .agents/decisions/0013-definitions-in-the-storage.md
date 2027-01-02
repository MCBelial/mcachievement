---
name: 0013 Definitions in the Storage, Rewards as Tool Calls
description: Achievements are rows of the storage that change at run time, and a reward is a stored call of an AI tool in the reward category.
tags:
  - agents/decision
date: 2027-01-02
status: accepted
related:
  - "[[0004-permission-node-per-tool]]"
  - "[[0009-central-server-storage]]"
---

# 0013 Definitions in the Storage, Rewards as Tool Calls

## Context

The owner wants achievements created by operators and AI without a restart, with rewards of other plugins.

## Decision

- Definitions are in `mcachievement_definitions` or on the central server. The settings block is removed, not seeded.
- A reward is `{tool, arguments}`, run through `AgentService` as the server. Only tools of `AgentTool.REWARD_CATEGORY`, and only when the editor holds the tool's permission.
- The AI reads reward tools through two tools of this plugin, names first and one schema on demand, instead of loading the tools of other plugins.
- Progress is keyed by `PlayerScopes#scopeOf`, looked up at each call.

## Consequences

- No compile dependency on a reward plugin. Rewards need MCAgents.
- Every server reads the definitions every 30 seconds.
- Progress tables of 0.14.0 and older do not fit. Nothing converts them.
