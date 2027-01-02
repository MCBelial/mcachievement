# AI tools

When [MCAgents](https://github.com/MCPaimon/mcagents) is installed, MCAchievement registers
its tools with it at enable, filed under the MCAgents category `achievement`. MCAgents is a
**soft dependency**. Without it the enable log says so once, commands still work and rewards cannot be set or given.

| Tool | Node | Default | Confirms | What it does |
|---|---|---|---|---|
| `achievement_list` | `mcbelial.mcachievement.tool.achievement_list` | `true` | no | Lists the achievements. |
| `achievement_get_my_progress` | `mcbelial.mcachievement.tool.achievement_get_my_progress` | `true` | no | The caller's own counts, unlocks and score. |
| `achievement_get_player_progress` | `mcbelial.mcachievement.tool.achievement_get_player_progress` | `op` | no | The unlocks with their dates, counts and score of one `player`, a name or a UUID, also offline, in every realm. |
| `achievement_info` | `mcbelial.mcachievement.tool.achievement_info` | `true` | no | One achievement; editors also see its rewards. |
| `achievement_create` | `mcbelial.mcachievement.tool.achievement_create` | `op` | yes | Creates an achievement. |
| `achievement_edit` | `mcbelial.mcachievement.tool.achievement_edit` | `op` | yes | Changes one. |
| `achievement_delete` | `mcbelial.mcachievement.tool.achievement_delete` | `op` | yes | Deletes one and its progress. |
| `achievement_award` | `mcbelial.mcachievement.tool.achievement_award` | `op` | yes | Awards to an online `player`, or to `account_type` + `account_uuid`. |
| `achievement_revoke` | `mcbelial.mcachievement.tool.achievement_revoke` | `op` | yes | Takes one back. |
| `achievement_reward_retry` | `mcbelial.mcachievement.tool.achievement_reward_retry` | `op` | yes | Runs the rewards again. |
| `achievement_list_rewards` | `mcbelial.mcachievement.tool.achievement_list_rewards` | `op` | no | The reward tools of other plugins, one line each. |
| `achievement_reward_schema` | `mcbelial.mcachievement.tool.achievement_reward_schema` | `op` | no | The arguments of one reward tool. |

The last two keep a conversation small: the AI reads the names of the reward tools, then the arguments of the one it
needs, without loading the tools of other plugins.

Every tool fails closed: a caller that cannot be identified, or is not allowed, gets an
answer beginning `Error:` and nothing changes.

## Known limit

MCAgents has no way to unregister a tool. After reloading MCAchievement on its own, the old
tools answer with an error until MCAgents restarts too.

## Permissions

MCAgents only offers a player the tools they are OP for or hold the node of, and checks the node again when the tool runs.
The server caller is never restricted. `mcbelial.mcachievement.tool.*` grants the tools with a `true` default.
