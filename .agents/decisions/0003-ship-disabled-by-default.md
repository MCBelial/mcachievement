---
name: 0003 Ship Disabled by Default
description: Every platform config.yml ships enable false so storage is chosen before the plugin first runs.
tags:
  - agents/decision
date: 2026-11-13
status: accepted
related:
  - "[[2026-11-13-disabled-default]]"
---

# 0003 Ship Disabled by Default

## Context

A fresh install must not open a database nobody chose.

## Decision

Start every platform `config.yml` with `enable: false`. While it is false the plugin logs one warning and disables itself before reading achievements or opening storage. A missing key reads as `true`, so upgrading servers keep running.

## Consequences

Releases 0.3.1 onward ship the flag. All four platform `config.yml` files must carry it.

## Evidence

- [[2026-11-13-disabled-default]]
- `platforms/engine/src/main/resources/config.yml`
