# 0.1.0

**Released:** 2026-10-03

The first release: the scaffold and the contracts. There is no achievement content yet and
no persistent storage, so nothing is awarded by gameplay. What this version delivers is the
platform the features will be built on, and the boundaries that keep them buildable.

## Added

- **The `api` module.** Contracts only, with nothing that runs or loads: the
  `MCAchievementProvider` interface third-party plugins call, the `Achievement` and
  `AchievementProgress` records, the `AchievementCategory` enum, `AchievementRegistry`, and
  the `AchievementStore` abstract class. Every operation that can touch storage returns a
  `CompletableFuture`.
- **The `common` module.** A RAM-first async data layer over that contract.
  `AchievementCache` publishes the in-flight future rather than the value, so N concurrent
  readers of a cold key produce one load instead of N. `CachedAchievementRegistry` holds the
  same property across threads with a compare-and-set, because Folia ticks regions in
  parallel. `AchievementService` updates the cache before it touches storage, so a player
  sees an unlock on the next read while the write is still in flight.
- **`PlatformScheduler`.** Five methods — for an entity, for a location, global, async, and
  a repeating background job — plus the `Schedulers` static access point and `PlatformTask`.
  This is the abstraction that lets one jar serve both servers.
- **`PaperPlatformScheduler` and `FoliaPlatformScheduler`.** Paper's implementation uses
  Paper's region-aware schedulers rather than `BukkitScheduler`, because
  `BukkitScheduler.runTask` throws off the main thread and the async-to-sync hop is the
  pattern this plugin depends on. Paper has backported Folia's scheduler surface, so the two
  implementations are currently identical; they remain separate because they compile against
  different artifacts and are where the platforms will diverge.
- **`TranslatableText`.** Every user-facing string is a `Component.translatable()` with an
  English fallback compiled in, so a client with no translation still renders something.
- **`MCAchievementEnginePlugin`.** Detects the server at enable time and installs the
  matching scheduler before anything else runs, then publishes the provider through
  Bukkit's `ServicesManager`.
- **A universal shaded jar.** `MCAchievement-<version>.jar` carries both scheduler
  implementations and exactly one `plugin.yml`, so a server owner picks nothing and
  downloads once.
- **`ArchitectureBoundaryTest`.** Reads the four platform modules' sources and fails the
  build when one of them names a storage internal, naming the file and line. Three
  supporting tests fail when the scan would read nothing.
- **The `wiki/` documentation tree** and a `README.md` that points into it.

## Changed

- **`platforms:bukkit:core` compiles against `paper-api` instead of the Spigot API.** Every
  user-facing string in that module must be a `Component.translatable()`, and Adventure is
  not in the Spigot API, so the Spigot API cannot satisfy what `core` must do. Paper is safe
  on both targets because `folia-api` is a superset of `paper-api`.

## Notes

- **No persistent storage.** `SqlAchievementStore` compiles against the `AchievementStore`
  contract, but no SQL dialect or driver has been chosen, so the `AchievementStorage` facade
  offers only `MEMORY`. Progress is lost on restart.
- **No achievement content, commands, permissions, or configuration file.**
- **No CI and no `LICENSE`.** A license type, holder, and year are legal statements and are
  never supplied by a tool.