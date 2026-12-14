---
name: Async and Threading
description: CompletableFuture everywhere, never block the game thread, and the Folia scheduler rules for mcachievement.
tags:
  - agents/domain
  - area/concurrency
related:
  - "[[repository-rules]]"
  - "[Add a Storage Backend](../skills/add-storage-backend/SKILL.md)"
  - "[[0002-never-block-the-game-thread]]"
source-paths:
  - api/
  - common/
  - bukkit/src/main/java/io/github/mcbelial/mcachievement/bukkit/scheduler/
updated: 2026-12-05
---

# Async and Threading

No database call blocks the game thread, and scheduler work goes through `PlatformScheduler`.

## The strict rule

* **No database read or write may ever block the main Bukkit/Folia thread.** Not with
  `.join()`, not with `.get()`, not with a synchronous JDBC call dressed up as async.
* **Every `api` operation returns a `CompletableFuture`.** An API that blocks is an API
  that forces every caller to block.
* **Compose, do not wait.** Chain with `thenApply` / `thenCompose` / `allOf`. A future
  that is waited on synchronously has moved the block somewhere else, not removed it.

## Where the work runs

* Persistence runs on a daemon `ExecutorService` and hands back a `CompletableFuture`.
* `common` answers from its RAM cache when the data is present, and loads through to
  storage asynchronously when it is not — so a downstream module never reads the database
  for data that is already held.
* Hop back to a scheduler **only** for the final step that must touch world state, an
  entity, or an inventory, and only for that step.

## Why

* Blocking the main thread stalls the whole server — or, on Folia, a whole region.
* Keeping I/O off the game thread is what lets the same logic run unchanged on PaperMC and
  Folia.
* RAM-first with an async write behind it is the difference between a cache that serves a
  command instantly and one that waits on a query.

## Folia is not one thread

Folia replaces the single main thread with region-based parallelism. A task must run on
the scheduler that owns the data it touches.

* **Region scheduler** — runs on the region owning a location or an entity's chunk. Use
  for world and block mutation.
* **Entity scheduler** — follows a specific entity across region transfers. Use for player
  inventory and per-player state.
* **Global region scheduler** — for region-independent work such as a world-wide timer.
  Use sparingly.

Shared and platform code **never** call a Bukkit or Folia scheduler directly. It goes
through the `PlatformScheduler` abstraction in `bukkit`, with the concrete
implementation chosen at enable time. That is what lets one jar serve every server.

## Concurrency in the data layer

Folia runs regions concurrently, so anything in `common` that is shared between them must
be safe for concurrent use: `ConcurrentHashMap` rather than `HashMap`, immutable snapshots
rather than live views handed across a thread boundary, and no unsynchronised lazy
initialisation.
