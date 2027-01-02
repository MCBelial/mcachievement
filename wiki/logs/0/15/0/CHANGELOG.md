# Changelog: 0.15.0

**Released:** 2027-01-02

Operators and the AI create achievements while the server runs, and unlocking one can give a reward.

## Added

- Commands to list, create, change, delete, award and revoke achievements, each with its own permission, and AI tools for the same.
- Achievements that count kills, broken blocks, crafted items, fish and joins.
- Rewards from other plugins, set with a command or the AI. They need MCAgents.
- With MCRealm, every realm has its own progress and unlocks.
- More entries in the event and audit log: progress, rewards, changes and revokes.

## Changed

- Achievements are no longer read from the settings.
- The permission of the award tool is now `mcbelial.mcachievement.tool.achievement_award`.

## Upgrading

Stop the server, update MCLibs to 0.16.0 or newer, replace the jar and delete `plugins/MCAchievement/mcachievement.db`, because old progress does not fit. Start the server and create your achievements again. With a central server, update it first. That also drops the progress it holds.
