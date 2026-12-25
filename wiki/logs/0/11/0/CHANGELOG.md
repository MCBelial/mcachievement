# Changelog: 0.11.0

**Released:** 2026-12-25

Fixes from a security check of the plugin.

## Fixed

- An old list in memory can no longer replace achievements that another server awarded.
- After a failed save, awarding the achievement again saves it. Before, the answer was "already unlocked".
- The last awards are saved before the server stops.
- When the SQLite file cannot be opened at first, the plugin tries again.

## Changed

- An AI agent asks a person before it awards an achievement.
- The central server must have an `https` address, unless it runs on the same machine. An issued key (`mcc_...`) signs each request and is never sent.

## Upgrading

Needs MCLibs 0.7.0 or newer. Update MCLibs first, then replace the jar and restart. Update the
central server too, when you use one: only its newest version adds awards instead of replacing the list.
