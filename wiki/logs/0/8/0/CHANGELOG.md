# Changelog — 0.8.0

**Released:** 2026-12-24

Servers of a network can share achievement progress through the MCEngine central server.

## Added

- `database.type: central` and the `central_server` block (`url`, `token`, `timeout_seconds`) in
  `config.yml`. It needs `MCEngine/server-axum` 1.0.0 or newer.

## Changed

- Built and tested against the Minecraft 26.4 API. The same jar still runs on 26.3. Folia has no
  26.4 version yet.
- Every library is at its newest release, which removes versions with known vulnerabilities. MCLibs
  now downloads the database drivers for every plugin.
- A player who quits, and `unload(Account)`, write progress only when it is not stored yet, so
  leaving one server does not overwrite what another one saved since.

## Upgrading

1. Replace the MCAchievement jar, update MCLibs to 0.4.0 or newer, and restart. Commands, permission nodes, tables and stored
   progress are unchanged, and SQLite stays the default.
2. To use the central server, add the `central_server` block from
   [Accounts and storage](../../../../information/accounts-and-storage.md#central-server) to your
   `config.yml`, set `database.type` to `central` and restart. Progress in the SQLite file is not
   copied.
