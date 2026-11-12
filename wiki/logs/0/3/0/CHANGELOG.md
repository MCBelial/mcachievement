# Changelog — 0.3.0

**Released:** 2026-11-12

A minor release. Every MCAchievement AI tool names a permission node, so MCAgents 6.9.0 and
later only offer a player the tools they may use and no tokens go on the rest.

## Added

- `PluginTool#getPermission()`, answered to MCAgents through the tool adapter (#18).
- `mcbelial.mcachievement.tool.achievement_list` (`default: true`) for `achievement_list` (#18).
- `mcbelial.mcachievement.tool.achievement_get_my_progress` (`default: true`) for `achievement_get_my_progress` (#18).

## Changed

- `achievement_award` is only offered to operators and holders of `mcbelial.mcachievement.agent.award` (#18).

## Upgrading

Drop in the new jar. Players keep the tools they have today; deny a node to hide one.
Older MCAgents versions ignore the nodes.
