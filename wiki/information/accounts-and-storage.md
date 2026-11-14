# Accounts and storage

## Who progress belongs to

Achievement progress belongs to an **account**: an `account_type` plus an `account_uuid`,
the same pair MCEconomy keys wallets by. The same UUID under two types is two accounts.

A player's account is always `player` + the player's UUID. MCAchievement does not read
MCIdentity: it keeps one character per player UUID, wearing one profession at a time, so
the profession worn never moves a player's progress. The enable log says:

```
Achievement progress belongs to players.
```

Other plugins resolve a player's account through `MCAchievementProvider#accountOf` rather
than deciding for themselves — see the [API surface](../reference/api-surface.md).

## Storage

`database.type` in `config.yml` picks the backend. A fresh `config.yml` ships `enable: false`,
so nothing is opened until this is set and `enable` is turned on:

| Type | What it is |
|---|---|
| `sqlite` | The default. A file in the plugin folder, `mcachievement.db` unless `database.sqlite.file` says otherwise. The driver, `org.xerial:sqlite-jdbc`, is downloaded by the server through the plugin.yml `libraries` section. |
| `memory` | Progress in RAM, lost on restart. For tests and throwaway servers. |

The progress table:

```sql
CREATE TABLE mcachievement_progress (
    account_type   VARCHAR(50)  NOT NULL,
    account_uuid   VARCHAR(36)  NOT NULL,
    achievement_id VARCHAR(128) NOT NULL,
    tier           INT          NOT NULL,
    unlocked_at    BIGINT,              -- epoch milliseconds, NULL while locked
    PRIMARY KEY (account_type, account_uuid, achievement_id)
);
```

Every statement is prepared with bound values, and all SQL runs on one background thread,
so the game thread never waits on the file and SQLite never sees two writers.

### Upgrading from 0.1.0

A 0.1.0 table keyed by `player_id` is migrated **in place** on the first start: in one
transaction the old table is renamed aside, the new one is created under the same name,
every row is copied as `account_type = 'player'`, `account_uuid = player_id`, and the old
table is dropped. A failure rolls the whole step back and leaves the old table untouched.
Those rows are exactly the accounts players resolve to.

## Achievement definitions

Definitions are configuration, not player data, and are never stored in the database. Each
key under `achievements:` in `config.yml` is an achievement id:

```yaml
achievements:
  explorer:
    category: exploration   # progression, exploration, combat, gathering or special
    name: "Explorer"
    description: "Visit another dimension."
    icon: "minecraft:compass"
    points: 10
    hidden: false
```

A malformed entry is skipped with one warning naming it; the rest still load. An id never
changes once players have earned it, because progress rows refer to it.
