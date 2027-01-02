# Changelog: 0.17.0

**Released:** 2027-01-02

A reward with a mistake is refused when you set it, and you see it when a reward fails.

## Added

- `/achievement` is a short name of `/mcachievement`.
- A player reads `Achievement unlocked: ...` when they unlock one.
- The console and the log say why a reward failed.

## Changed

- Setting a reward checks its arguments: a missing one, an unknown one and a missing `{player}` are refused.
- Creating or changing an achievement shows what unlocks it and what it gives.

An achievement that is unlocked already does not give its reward again. Run `/achievement reward retry <player> <id>` for it. To give a title that does not exist yet, use the reward `give_new_title` of MCMembership 5.1.0.

## Upgrading

Stop the server, replace the jar and start it.
