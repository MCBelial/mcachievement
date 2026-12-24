---
name: add-storage-backend
description: Steps for adding a database.type backend behind the AchievementStore contract and the AchievementStorage facade.
metadata:
  tags: agents/skill area/storage
  related: "async-and-threading repository-rules"
  updated: "2026-12-24"
---

# Add a Storage Backend

Rules this task must keep: every call returns a `CompletableFuture` and never blocks a game
thread, and server code reaches storage only through `AchievementStorage`.

## When to Use

- A new storage backend is added next to SQLite, the central server and memory.

## Steps

1. **Implement the contract.** Add the backend in
   `common/src/main/java/io/github/mcbelial/mcachievement/common/storage/`, implementing
   every method of `api/.../storage/AchievementStore`. For a JDBC database, first check
   whether `SqlAchievementStore` (which takes a connection supplier) and `ProgressSchema`
   already fit the dialect. Keep the shared `accounts` table as described in
   `wiki/information/accounts-and-storage.md`.
2. **Open it through the facade.** Add a constant to `AchievementStorage.Backend` (which
   also makes `AchievementStorage.parse` accept the name), and a case in
   `AchievementStorage.open`. Add a factory method, as `openCentral`, when the backend needs more than a
   file path. `bukkit` never names the backend class;
   `ArchitectureBoundaryTest` fails if it does.
3. **Read its settings.** Read any new `database.<type>.*` or `central_server.*` keys in
   `bukkit/.../config/StorageConfig.open` and pass them to the facade.
4. **Add the driver.** A driver that MCLibs does not list yet goes into the `plugin.yml` of MCLibs
   (`MCEngine/plugin-libs`) first, and MCLibs is released. Then add it as `compileOnly` in
   `common/build.gradle`, at the version MCLibs lists. Never add a `libraries` block here and
   never shade a driver.
5. **Ship the config.** Add the type to the storage comment and its block under `database`
   in `platforms/engine/src/main/resources/config.yml`.
6. **Test.** Add a test under
   `common/src/test/java/io/github/mcbelial/mcachievement/common/storage/` that opens the
   backend through `AchievementStorage`, as `SqlAchievementStoreTest` does. Run `./gradlew build`. `GITHUB_ACTOR` and `GITHUB_TOKEN` (`read:packages`) must be in the environment, because the MCLibs libraries come from GitHub Packages.
7. **Docs.** Add a row to the `Storage` table in
   `wiki/information/accounts-and-storage.md`.

## Related

- [[async-and-threading|Async and Threading]]
- [[repository-rules|Repository Rules]]
