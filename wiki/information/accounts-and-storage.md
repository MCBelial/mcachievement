# Accounts and storage

## Who progress belongs to

Achievement progress belongs to an **account**: an `account_type` plus an `account_uuid`,
the same pair every account-keyed plugin uses. The same UUID under two types is two accounts.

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

Every account with progress is registered in `accounts`, the table MCAchievement shares
with MCMultiverse, MCRealm and every other plugin keyed by `account_type` + `account_uuid`:

```sql
CREATE TABLE IF NOT EXISTS accounts (account_type TEXT NOT NULL, account_uuid TEXT NOT NULL, created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP, updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP, PRIMARY KEY (account_type, account_uuid));
```

The statement is `common/src/main/resources/schema/accounts/sqlite.sql`, byte-identical to
the copy in every plugin that shares the table, and `SharedAccountsChecksumTest` pins its
SHA-256. Whichever plugin starts first creates it; `plugin.yml` soft depends on MCMultiverse
and MCRealm so that, when installed, they start first. MCAchievement never creates
`account_property`, which belongs to MCMultiverse and MCRealm.

The progress table:

```sql
CREATE TABLE mcachievement_progress (
    account_type   TEXT         NOT NULL,
    account_uuid   TEXT         NOT NULL,
    achievement_id VARCHAR(128) NOT NULL,
    tier           INT          NOT NULL,
    unlocked_at    BIGINT,              -- epoch milliseconds, NULL while locked
    PRIMARY KEY (account_type, account_uuid, achievement_id),
    FOREIGN KEY (account_type, account_uuid) REFERENCES accounts (account_type, account_uuid)
);
```

Saving progress inserts the account into `accounts` if it is missing, in the same
transaction, before the rows are written. Every connection turns SQLite's `foreign_keys`
on, so a row can never name an unregistered account. Every statement is prepared with bound
values, and all SQL runs on one background thread, so the game thread never waits on the
file and SQLite never sees two writers.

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
