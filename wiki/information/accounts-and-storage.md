# Accounts and storage

## Who progress belongs to

Achievement progress belongs to an **account**: an `account_type` plus an `account_uuid`,
the same pair every account-keyed plugin uses. The same UUID under two types is two accounts.

A player's account is always `player` + the player's UUID. MCAchievement does not read
MCIdentity: it keeps one character per player UUID, wearing one profession at a time, so
the profession worn never moves a player's progress.

Other plugins resolve a player's account through `MCAchievementProvider#accountOf` rather
than deciding for themselves — see the [API surface](../reference/api-surface.md).

## Storage

`database.type` in `config.yml` picks the backend. A fresh `config.yml` ships `enable: false`,
so nothing is opened until this is set and `enable` is turned on:

| Type | What it is |
|---|---|
| `sqlite` | The default. A file in the plugin folder, `mcachievement.db` unless `database.sqlite.file` says otherwise. The driver, `org.xerial:sqlite-jdbc`, is downloaded by the server through the plugin.yml `libraries` section. |
| `central` | The MCEngine central server, shared by every server of the network. See [Central server](#central-server). |
| `memory` | Progress in RAM, lost on restart. For tests and throwaway servers. |

With SQLite, every account with progress is registered in `accounts`, the table MCAchievement shares
with MCMultiverse, MCRealm and every other plugin keyed by `account_type` + `account_uuid`:

```sql
CREATE TABLE IF NOT EXISTS accounts (account_type TEXT NOT NULL, account_uuid TEXT NOT NULL, created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP, updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP, PRIMARY KEY (account_type, account_uuid));
```

MCLibs holds the statement, so every plugin creates the same table, and whichever starts first
creates it. `plugin.yml` soft depends on MCMultiverse and MCRealm so that, when installed, they
start first. MCAchievement never creates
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

## Central server

Set `database.type: central` to keep the progress of a whole network in one place. It needs
[`MCEngine/server-axum`](https://github.com/MCEngine/server-axum) 1.0.0 or newer. An older
central server does not know MCAchievement and answers every request with 404.

```yaml
database:
  type: central

central_server:
  url: "https://server.com"   # base URL, no trailing slash
  token: ""                   # the server's MCCENTRAL_SERVER_API_KEY
  timeout_seconds: 10
```

MCAchievement does not start while `url` is not an HTTP address or `token` is empty. Use
`https`, because the token is sent with every request.

| Request | Meaning |
|---|---|
| `GET /health` | Asked once at start. When it fails, the console says so and MCAchievement keeps running. |
| `GET /api/mcachievement/accounts/{type}/{uuid}/progress` | Reads an account, when it is first needed. |
| `PUT /api/mcachievement/accounts/{type}/{uuid}/progress` | Replaces every record of an account, on each award. |

Both use `{"progress":[{"achievementId":"first_steps","tier":1,"unlockedAt":1735000000000}]}`,
where `unlockedAt` is epoch milliseconds, or null while locked.

When the server cannot be reached, an award fails and says so. An account that was already in
memory keeps the unlock, and the next award or the player's quit writes it. An account that
could not be read is not changed, so a failure never replaces stored progress with less.

Progress is read again when a player joins another server. Two servers that award the same
account at the same moment can overwrite each other, so a plugin with accounts of its own, such
as clans, should award them on one server, and call `unload` when it is done.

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
