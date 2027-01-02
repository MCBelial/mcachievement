# Accounts and storage

## Who progress belongs to

Achievement progress belongs to an **account**: an `account_type` plus an `account_uuid`,
the same pair every account-keyed plugin uses. The same UUID under two types is two accounts.

A player's account is always `player` + the player's UUID. MCAchievement does not read
MCIdentity: it keeps one character per player UUID, wearing one profession at a time, so
the profession worn never moves a player's progress.

Other plugins resolve a player's account through `MCAchievementProvider#accountOf` rather
than deciding for themselves — see the [API surface](../reference/api-surface.md).

## Settings

MCAchievement has no `config.yml`. MCLibs keeps the settings of every plugin in one database, and all servers that
share this database have the same settings. Without any setup, MCAchievement runs on the defaults below.

There are two ways to change a setting:

* **Ask the AI:** `/mcachievement chat` or `/mcachievement ask <text>`, such as "use the central server". This needs MCAgents and
  MCAgentsChat, and the node `mcbelial.mcachievement.command.settings`, which operators have. The AI never gets a password, token or key:
  you type it in the chat when you are asked, and it goes straight into the database, encrypted.
* **By command:** `/mclibs settings set MCAchievement <setting> <value>`, in the game or in the console, for operators. `/mclibs settings get
  MCAchievement` shows every setting. A password, token or key is set with `/mclibs settings secret MCAchievement <setting>`: you type it
  after the command, when you are asked. This needs MCLibs 0.16.0 or newer, which ignores a `config.yml` in the folder of a plugin.

A change counts after a restart. [Settings of every plugin](https://github.com/MCEngine/mclibs/blob/master/wiki/guides/settings.md)
explains how servers share settings, the key file, and settings of one server only.

When MCLibs uses a shared database that MCAchievement supports, MCAchievement keeps its data there too. Set `database.type` only when MCAchievement should use
another one.

## Storage

`database.type` in the settings picks the backend. A fresh install uses SQLite, so nothing has to
be set up first:

| Type | What it is |
|---|---|
| `sqlite` | The default. A file in the plugin folder, `mcachievement.db` unless `database.sqlite.file` says otherwise. The driver, `org.xerial:sqlite-jdbc`, comes with MCLibs. |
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

The tables:

```sql
CREATE TABLE mcachievement_definitions (
    id         VARCHAR(64) NOT NULL PRIMARY KEY,
    definition TEXT        NOT NULL       -- JSON: name, trigger, count, rewards and the rest
);

CREATE TABLE mcachievement_progress (
    account_type   TEXT        NOT NULL,
    account_uuid   TEXT        NOT NULL,
    achievement_id VARCHAR(64) NOT NULL,
    scope          VARCHAR(64) NOT NULL,  -- the realm, empty without MCRealm
    amount         INT         NOT NULL,  -- how far the count is
    unlocked_at    BIGINT,                -- epoch milliseconds, NULL while locked
    PRIMARY KEY (account_type, account_uuid, achievement_id, scope),
    FOREIGN KEY (account_type, account_uuid) REFERENCES accounts (account_type, account_uuid)
);
```

Saving progress inserts the account into `accounts` if it is missing, in the same
transaction, before the rows are written. Every connection turns SQLite's `foreign_keys`
on, so a row can never name an unregistered account. Every statement is prepared with bound
values, and all SQL runs on one background thread, so the game thread never waits on the
file and SQLite never sees two writers.

A progress table made by 0.14.0 or older is not converted. Delete `mcachievement.db` once when you update.

## Central server

Set `database.type: central` to keep the progress of a whole network in one place. It needs
[`MCEngine/server-axum`](https://github.com/MCEngine/server-axum) with the achievement definition routes. An older
central server cannot keep definitions, so MCAchievement has no achievements on it.

```yaml
database:
  type: central

central_server:
  url: "https://server.com"   # base URL, no trailing slash; https, except for this machine
  token: ""                   # an issued key of the server, or its master key
  timeout_seconds: 10
```

MCAchievement does not start while `url` does not begin with `https://` (plain `http` is
allowed only to a server on this machine) or `token` is empty. An issued key (`mcc_...`) is
recommended: one per game server, scoped to what its plugins need. It signs each request and
is never sent itself. The master key (`MCCENTRAL_SERVER_API_KEY`) works too.

| Request | Meaning |
|---|---|
| `GET /health` | Asked once at start. When it fails, the console says so and MCAchievement keeps running. |
| `GET /api/mcachievement/accounts/{type}/{uuid}/progress` | Reads an account, when it is first needed. |
| `PUT /api/mcachievement/accounts/{type}/{uuid}/progress` | Sends the records of an account, on an unlock and every 30 seconds. The server keeps every unlock it already has, and the higher count. |
| `DELETE /api/mcachievement/accounts/{type}/{uuid}/progress/{id}?scope=` | Revokes one achievement of an account. |
| `GET /api/mcachievement/definitions` | Reads the achievements, at start and every 30 seconds. |
| `PUT` or `DELETE /api/mcachievement/definitions/{id}` | Saves or deletes an achievement. |

Progress is `{"progress":[{"achievementId":"pig_hunter","scope":"","count":1,"unlockedAt":1735000000000}]}`,
where `unlockedAt` is epoch milliseconds, or null while locked.

When the server cannot be reached, an award fails and says so. An account that was already in
memory keeps the unlock, and the same award made again, the next award or the player's quit
writes it. An account that
could not be read is not changed, so a failure never replaces stored progress with less.

Progress is read again each time a player joins. An account that is no player, such as a clan,
stays in memory until its plugin calls `unload`, so an award made on another server does not show
before that.

## When the server stops

MCAchievement waits up to 10 seconds for the last writes. When SQLite cannot be opened, for
example because a backup holds the file, the next read or award tries again.

## Achievement definitions

Definitions are kept in the storage, not in the settings. Create them with commands or the AI, as
[Achievements](../guides/achievements.md) says. An `achievements` block in the settings of an older version is ignored.
