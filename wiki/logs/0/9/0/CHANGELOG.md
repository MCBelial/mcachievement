# Changelog: 0.9.0

**Released:** 2026-12-24

MCAchievement can tell you when a newer version exists.

## Added

- `/mcachievement version check` tells you whether a newer version of MCAchievement exists. It
  needs `mcbelial.mcachievement.command.version`, which operators have by default.
- MCAchievement makes the same check once after every server start and writes the result to the
  server log.

## Changed

- Needs MCLibs 0.5.0 or newer.

## Upgrading

Update MCLibs to 0.5.0 or newer together with MCAchievement, then restart. Data and existing
commands and permissions did not change. `config.yml` did not change.
