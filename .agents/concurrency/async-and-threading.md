---
name: Async and Threading
description: CompletableFuture everywhere, never block the game thread, and what Folia means for mcachievement.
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
updated: 2026-12-25
---

# Async and Threading

No database call blocks the game thread. Nothing in the plugin schedules work on a server thread today.

## The strict rule

* **No database read or write may ever block the main Bukkit/Folia thread.** Not with
  `.join()`, not with `.get()`, not with a synchronous JDBC call dressed up as async.
* **Every `api` operation returns a `CompletableFuture`.** An API that blocks is an API
  that forces every caller to block.
* **Compose, do not wait.** Chain with `thenApply` / `thenCompose` / `allOf`. A future
  that is waited on synchronously has moved the block somewhere else, not removed it.

## Where the work runs

* SQLite runs on a daemon `ExecutorService`, the central server on the threads of the JDK HTTP client. Both hand back a `CompletableFuture`.
* Saves of one account never overlap, and a failed read fails its future. The central server merges a save into what it has. See [[0009-central-server-storage]].
* `MCAchievementLifecycle#stop` is the one place that waits: up to 10 seconds for the last writes, because a stopping server has no game thread left to protect.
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

Code here **never** calls a Bukkit or Folia scheduler directly. No feature needs one yet;
the first that does uses the `PlatformScheduler` of the MCLibs plugin instead of a copy.

## Concurrency in the data layer

Folia runs regions concurrently, so anything in `common` that is shared between them must
be safe for concurrent use: `ConcurrentHashMap` rather than `HashMap`, immutable snapshots
rather than live views handed across a thread boundary, and no unsynchronised lazy
initialisation.
