# AI tools

When [MCAgents](https://github.com/MCPaimon/mcagents) is installed, MCAchievement registers
three tools with it at enable, filed under the MCAgents category `achievement`. MCAgents is a
**soft dependency**: MCAchievement never compiles against it. The `tools` module mirrors
MCAgents' `AITool` interface and hands MCAgents a reflective proxy of the real one, built
from MCAgents' own class loader. Without MCAgents the enable log says so once and nothing
else changes.

| Tool | Who may call it | What it does |
|---|---|---|
| `achievement_list` | Anyone | Lists every visible achievement — id, category, name, description, points — and counts the hidden ones without naming them. |
| `achievement_get_my_progress` | An online player | The caller's own unlocked achievements, when each was unlocked, and their total score. Reads their current account, so with MCIdentity it is their active identity's progress. Never another player's. |
| `achievement_award` | The server, or an online player holding `mcbelial.mcachievement.agent.award` (default op) | Awards one achievement by `achievement_id` to an online `player` (by name, resolved to their current account) or to an account given as `account_type` + `account_uuid`. |

Every tool fails closed: a caller that cannot be identified, or is not allowed, gets an
answer beginning `Error:` and nothing changes.

## Known limit

MCAgents has no way to unregister a tool. After reloading MCAchievement on its own, the old
tools answer with an error until MCAgents restarts too.

## Permissions

Every tool has a permission node. MCAgents 6.9.0 and later only offer a player the
tools they are OP for or hold the node of, so nobody spends tokens on a tool they cannot
use, and they check the node again when the tool runs. The server caller is never
restricted. Older MCAgents versions ignore the nodes.

| Tool | Node | Default |
|---|---|---|
| `achievement_list` | `mcbelial.mcachievement.tool.achievement_list` | `true` |
| `achievement_get_my_progress` | `mcbelial.mcachievement.tool.achievement_get_my_progress` | `true` |
| `achievement_award` | `mcbelial.mcachievement.agent.award` | `op` |

`mcbelial.mcachievement.tool.*` grants every tool with a `true` default; deny one node to hide that tool from a player.
