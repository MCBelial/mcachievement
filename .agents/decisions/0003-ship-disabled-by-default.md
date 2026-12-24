---
name: 0003 Ship Disabled by Default
description: The config.yml ships enable false so storage is chosen before the plugin first runs.
tags:
  - agents/decision
date: 2026-11-13
status: superseded
superseded-by: "[[0011-runs-by-default]]"
related:
  - "[[2026-11-13-disabled-default]]"
---

# 0003 Ship Disabled by Default

## Context

A fresh install must not open a database nobody chose.

## Decision

Start `config.yml` with `enable: false`. While it is false the plugin logs one warning and disables itself before reading achievements or opening storage. A missing key read as `true` until 0.6.0, so upgrading servers kept running; it reads as `false` since.

## Consequences

Releases 0.3.1 onward ship the flag. `platforms/engine/src/main/resources/config.yml` must carry it.

## Evidence

- [[2026-11-13-disabled-default]]
- `platforms/engine/src/main/resources/config.yml`
