# Changelog — 0.3.1

**Released:** 2026-11-13

A patch release. MCAchievement gets an `enable` flag, and a fresh install starts switched
off so the server owner sets up storage before it first runs.

## Added

- `enable: false` at the top of every platform `config.yml`. While it is off the plugin
  logs one warning and disables itself before it opens storage (#21).

## Upgrading

Drop in the new jar. A `config.yml` from 0.3.0 or earlier has no `enable` key and is read
as on, so an installed server keeps running. On a new server, set up `database`, set
`enable: true`, and restart.
