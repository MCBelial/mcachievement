# Changelog — 0.4.0

**Released:** 2026-11-14

A minor release. MCIdentity 5.0.0 moved from identities to profession wearing: one
character per player UUID, wearing one profession at a time. MCAchievement no longer reads
MCIdentity, and every player's progress belongs to the player account.

## Changed

- A player always resolves to `account_type = player`, `account_uuid` = the player UUID
  (#24).
- `achievement_get_my_progress` answers for the player only (#24).
- Every platform `plugin.yml` declares `softdepend: [MCAgents]`; MCIdentity is no longer
  listed (#24).

## Removed

- `IdentitySource`, `MCIdentityBridge`, `PlayerAccounts.identities` and
  `AccountTypes.IDENTITY` (#24).

## Upgrading

Drop in the new jar. Rows stored under `identity` are not migrated; nothing is in
production. The table, config keys and tools are otherwise unchanged.
