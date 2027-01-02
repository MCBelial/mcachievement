---
name: Checked Rewards and Unlock Message
description: Release 0.17.0, rewards are checked when they are set and failures are visible.
tags:
  - agents/history
date: 2027-01-02
---

# Checked Rewards and Unlock Message

- `RewardCatalog` checks a reward against the JSON schema of its tool when it is set: required arguments, unknown ones and `{player}`.
- Creating and changing answers with the trigger and the rewards, so a person or an AI sees when one is missing.
- `AchievementAwards` tells the player about an unlock. `RewardRunner` writes why a reward failed to the console and the log.
- `/achievement` is an alias.
