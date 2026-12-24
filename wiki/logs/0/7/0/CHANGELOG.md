# Changelog — 0.7.0

**Released:** 2026-12-24

MCAchievement has one API class now, and skills that show other plugins how to use it. This
release breaks plugins built against 0.6.x.

## Added

- `unload(Account)` on `MCAchievementProvider`: writes an account's progress and drops it from memory.
- `definitions()` and `definitionsIn(category)` on `MCAchievementProvider`.
- Skills for plugin developers in `skills/`: list achievements, read progress, award and unload.

## Changed

- For plugin developers: `MCAchievementProvider` is a class in
  `io.github.mcbelial.mcachievement.common`, published as `mcachievement-common`.

## Removed

- The `io.github.mcbelial.mcachievement.api.MCAchievementProvider` interface and `AchievementService`.
- `registry()` and `AchievementRegistry` (use `definitions()`, `definition(id)` and `definitionsIn(category)`).
- `MCAchievementPlugin.provider()` (load the provider from the `ServicesManager`).

## Upgrading

1. Replace the MCAchievement jar and restart. Permission nodes, `config.yml`, tables and
   stored progress are unchanged.
2. Plugins built against MCAchievement: compile against `mcachievement-api` and
   `mcachievement-common` 0.7.0 and change the import of the provider.
