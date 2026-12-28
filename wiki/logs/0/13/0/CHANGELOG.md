# Changelog: 0.13.0

**Released:** 2026-12-28

MCAchievement keeps an event log and an audit log.

## Added

- `/mcachievement log events` shows what happened, and `/mcachievement log audit` who changed what, with filters for the player, the type, the severity, the time and the server. Both need `mcbelial.mcachievement.command.log`, which operators have. Whoever has it can also ask the AI, with `/mcachievement ask`.
- Entries of MCAchievement itself:
  - `achievement.unlocked`: A player unlocked an achievement, and which one.
- Every use of a command, every menu, every use of an AI tool, each changed setting, failed and slow database calls, warnings, the start and the stop are recorded too.

The log never holds chat, passwords, tokens, keys, addresses, coordinates or items.

## Upgrading

Stop the server, update MCLibs to 0.14.0 or newer, replace the jar and start the server. Permissions you set stay as they are. With `database.type: central` in MCLibs, the central server needs 1.8.0 or newer.
