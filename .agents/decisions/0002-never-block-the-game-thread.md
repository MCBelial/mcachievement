---
name: 0002 Never Block the Game Thread
description: No database read or write blocks the main thread, and every api operation returns a CompletableFuture.
tags:
  - agents/decision
date: 2026-10-02
status: accepted
related:
  - "[[async-and-threading]]"
---

# 0002 Never Block the Game Thread

## Context

Blocking the main thread stalls a server, or a region on Folia.

## Decision

Persist on a daemon executor, return `CompletableFuture` from every `api` operation, answer from the RAM cache when possible, and hop to a scheduler only for the final world, entity or inventory step through `PlatformScheduler`.

## Consequences

Shared code never calls a Bukkit or Folia scheduler directly. Shared data structures in `common` must be concurrent-safe.

## Evidence

- [[async-and-threading]]
- `ArchitectureBoundaryTest` in `common/src/test/java/`
