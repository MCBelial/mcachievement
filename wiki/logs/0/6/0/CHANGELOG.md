# Changelog — 0.6.0

**Released:** 2026-12-22

A smaller MCAchievement. The code it shared with other MCEngine family plugins now comes from
the MCLibs plugin, code nothing used is gone, and awards are safe when two happen at once.

## Changed

- MCAchievement needs the MCLibs plugin, 0.1.0 or newer.
- MCAgents stays optional. The AI tools need MCAgents 7.0.0 or newer.
- A `config.yml` without an `enable` key counts as off. Before, it counted as on.
- For plugin developers: `Account` and `AccountTypes` are the MCLibs classes in
  `io.github.mcengine.mclibs.api.account`, `AchievementStore` is an interface, and the plugin
  class on every server is `io.github.mcbelial.mcachievement.bukkit.MCAchievementPlugin`.
- The build uses `io.github.mcengine.build-logic` 0.3.0 from the Gradle Plugin Portal.

## Removed

- Library members without a use: `AchievementRegistry#load`, `AchievementStore#loadAll`,
  `Achievement#GLOBAL_ID`, `isGlobal`, `withPoints` and `derivedId`,
  `AchievementProgress#advanced` and `AccountTypes.CLAN` (write `"clan"`).
- Library classes: `AbstractMCAchievementPlugin`, `Schedulers`, `PlatformScheduler`,
  `PlatformTask` and `BukkitPlatformScheduler` (MCLibs has a scheduler), `AsyncExecutor`,
  `PlayerAccounts` (use `Account.player`), and `PluginTool`, `ToolCaller` and
  `MCAgentsToolAdapter` (use the MCLibs `AgentTool` and `ToolCaller`).
- The SpigotMC, PaperMC and Folia jars of a local build. They were never released.

## Fixed

- Two awards of one achievement at the same moment both succeeded, and the second overwrote
  the unlock time. Only the first counts now.
- An award made while the player was leaving could erase their stored achievements.
- With `database.type: memory`, no achievement could be read or awarded.
- The `config.yml` comment claimed that a 0.1.0 table is migrated. It is not.

## Upgrading

1. Install MCLibs 0.1.0 or newer. If you use the AI tools, install MCAgents 7.0.0 or newer.
2. Check that `config.yml` has `enable: true`.
3. Replace the MCAchievement jar and restart. Tables, permission nodes and every other setting
   are unchanged.
4. Plugins built against MCAchievement: compile against the 0.6.0 libraries and
   `io.github.mcengine:plugin-libs-api`, and use the replacements above.
