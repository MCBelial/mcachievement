# Changelog — 0.5.0

**Released:** 2026-11-20

A minor release. Every account with progress is registered in `accounts`, the table
MCAchievement shares with MCMultiverse, MCRealm and the other plugins keyed by
`account_type` + `account_uuid`, and MCAchievement soft depends on MCMultiverse and MCRealm.

## Added

- The shared `accounts` table, created with the same SQLite statement as every plugin that
  shares it; a unit test pins its SHA-256 (#27).
- `MCMultiverse` and `MCRealm` in `softdepend` on every platform (#28).

## Changed

- `mcachievement_progress` uses `TEXT` account columns with a composite foreign key to
  `accounts`; an account is registered before its progress is saved (#27).
- SQLite connections enforce foreign keys (#27).

## Removed

- The 0.1.0 in-place migration (#27).

## Upgrading

Nothing is in production, so no migration is shipped: start on an empty database.
