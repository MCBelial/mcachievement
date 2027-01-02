# Achievements

An achievement has an id that never changes, a name you may change, a trigger, a count and rewards. Definitions are kept in
the storage, so every server that shares it has the same ones. A change counts at once; another server sees it within 30
seconds. A new server has none.

## Commands

`/achievement` is a short name of `/mcachievement`.

| Command | Permission | Default | What it does |
|---|---|---|---|
| `/mcachievement list` | `mcbelial.mcachievement.command.list` | everyone | The achievements. Hidden ones are only counted until unlocked. |
| `/mcachievement progress` | `mcbelial.mcachievement.command.progress` | everyone | Your counts, unlocks and score. |
| `/mcachievement info <id>` | `mcbelial.mcachievement.command.info` | everyone | One achievement. |
| `/mcachievement create <id> <trigger[:target]> <count> <name...>` | `mcbelial.mcachievement.command.create` | op | A new achievement. |
| `/mcachievement edit <id> <field> <value...>` | `mcbelial.mcachievement.command.edit` | op | Changes one field. |
| `/mcachievement delete <id>` | `mcbelial.mcachievement.command.delete` | op | Deletes it and everyone's progress with it. |
| `/mcachievement award <player> <id>` | `mcbelial.mcachievement.command.award` | op | Unlocks it for an online player, with its rewards. |
| `/mcachievement revoke <player> <id>` | `mcbelial.mcachievement.command.revoke` | op | Takes it back and resets the count. |
| `/mcachievement reward retry <player> <id>` | `mcbelial.mcachievement.command.reward` | op | Runs the rewards of an unlocked achievement again. |
| `/mcachievement reward list` | `mcbelial.mcachievement.command.reward` | op | The tools that can be a reward. |
| `/mcachievement reward schema <tool>` | `mcbelial.mcachievement.command.reward` | op | The arguments of one reward tool. |

The fields of `edit` are `name`, `description`, `category` (`progression`, `exploration`, `combat`, `gathering` or
`special`), `icon`, `points`, `hidden`, `trigger`, `count` and `reward`.

## Triggers

`kill`, `break`, `craft`, `fish`, `join` and `manual`. Write the target after a colon, such as `kill:zombie`,
`break:diamond_ore` or `craft:cake`. Without a target anything counts. `manual` is only unlocked by `award` or another
plugin.

```text
/mcachievement create pig_hunter kill:pig 1 Pig Hunter
/mcachievement create zombie_slayer kill:zombie 100 Zombie Slayer
```

A block that a player places and breaks again counts each time. Counts are written every 30 seconds and when the server
stops, so a crash can lose the last half minute. An unlock is written at once.

## Rewards

A reward is a call of an AI tool that another plugin offers as a reward, such as a title or a profession. It needs
MCAgents. `{player}` in an argument becomes the name of the player who unlocked.

```text
/mcachievement reward list
/mcachievement reward schema <tool>
/mcachievement edit zombie_slayer reward <tool> {"player":"{player}", ...}
/mcachievement edit zombie_slayer reward none
```

`reward <tool> <json>` adds a reward and `reward none` removes all. You may only set a reward whose permission you hold.
Changing the trigger or the count of an achievement with rewards needs that permission too.

A reward is checked when you set it: a missing or unknown argument and a missing `{player}` are refused. To give a title,
use `give_new_title` of MCMembership 5.1.0, which makes the title when it does not exist. `give_title` needs one that exists.

```text
/mcachievement edit zombie_slayer reward give_new_title {"player":"{player}","title":"zombie_slayer","display_name":"Zombie Slayer"}
```

The player reads `Achievement unlocked: ...` in the chat.

Rewards go to players only. A reward that fails is written to the console and, as `achievement.reward_failed`, to the log; run
`/mcachievement reward retry <player> <id>` once the cause is gone. A retry runs every reward of the achievement again.

## With the AI

`/mcachievement chat` does the same, for example "create an achievement for killing 100 zombies that gives the title
Zombie Slayer". See [AI tools](../reference/ai-tools.md).

## Chat alerts

MCAchievement tells players in the chat what happened to them. Each alert is a setting that you can turn off, with
`/mclibs settings set MCAchievement alerts.<name> false` or by asking the AI. It counts at once.

| Setting | The player is told |
| --- | --- |
| `alerts.unlocked` | They unlocked an achievement. |

## Realms

With MCRealm, every realm has its own counts and unlocks, so an achievement can be unlocked, and rewarded, once in each
realm. Without MCRealm, also with only MCMultiverse, there is one set for the whole server. Clans and other accounts that
are no player always have one set.
