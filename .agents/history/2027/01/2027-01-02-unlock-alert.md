---
name: Unlock Alert and Player Lookup
description: Release 0.18.0, the unlock message as a setting and the progress of any player for operators.
tags:
  - agents/history
date: 2027-01-02
---

# Unlock Alert and Player Lookup

- The unlock message goes through `PlayerAlerts` of MCLibs 0.20.0 with the setting `alerts.unlocked`.
- `achievement_get_player_progress` comes from `PlayerLookupTool`. It reads `everyProgressOf`, because the realm of an offline player is not known, and frees an offline player again.
