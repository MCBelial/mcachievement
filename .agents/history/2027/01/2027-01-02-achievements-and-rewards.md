---
name: Achievements and Rewards
description: Run-time achievement definitions, gameplay triggers, reward tool calls and per-realm progress, version 0.15.0.
tags:
  - agents/history
date: 2027-01-02
---

# Achievements and Rewards

- Definitions are in the storage; commands and eleven AI tools manage them. See [[0013-definitions-in-the-storage]].
- `TriggerListener` counts game events; unlocks call reward tools.
- Progress is keyed by scope too; MCLibs 0.16.0.
- Verified with Java 21 against the Paper 1.21 API only; no live server.
