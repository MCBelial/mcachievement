---
name: Add a Storage Backend
description: Steps for adding a database.type backend behind the AchievementStore contract and the AchievementStorage facade.
tags:
  - agents/skill
  - area/storage
related:
  - "[[async-and-threading]]"
  - "[[repository-rules]]"
updated: 2026-12-05
---

# Add a Storage Backend

Rules this task must keep: [[async-and-threading|Async and Threading]]
(every call returns a `CompletableFuture` and never blocks) and the storage boundary in
`wiki/information/architecture.md#the-storage-boundary`.

## When to Use

- A new storage backend is added next to SQLite and memory.

## Steps

1. **Implement the contract.** Add the backend in
   `common/src/main/java/io/github/mcbelial/mcachievement/common/storage/`, implementing
   every method of `api/.../storage/AchievementStore`. For a JDBC database, first check
   whether `SqlAchievementStore` (which takes a connection supplier) and `ProgressSchema`
   already fit the dialect. Keep the shared `accounts` table as described in
   `wiki/information/accounts-and-storage.md`.
2. **Open it through the facade.** Add a constant to `AchievementStorage.Backend` (which
   also makes `AchievementStorage.parse` accept the name), and a case in
   `AchievementStorage.open`. Add an `open` overload when the backend needs more than a
   file path. `bukkit` and the platform modules never name the backend class;
   `ArchitectureBoundaryTest` fails if they do.
3. **Read its settings.** Read any new `database.<type>.*` keys in
   `bukkit/.../config/StorageConfig.open` and pass them to the facade.
4. **Add the driver.** List a driver the server does not ship under `libraries` in all four
   `platforms/*/src/main/resources/plugin.yml`, never shaded.
5. **Ship the config.** Add the type to the storage comment and its block under `database`
   in all four `platforms/*/src/main/resources/config.yml`.
6. **Test.** Add a test under
   `common/src/test/java/io/github/mcbelial/mcachievement/common/storage/` that opens the
   backend through `AchievementStorage`, as `SqlAchievementStoreTest` does.
7. **Docs.** Add a row to the `Storage` table in
   `wiki/information/accounts-and-storage.md`.

## Related

- [[async-and-threading|Async and Threading]]
- [[repository-rules|Repository Rules]]
