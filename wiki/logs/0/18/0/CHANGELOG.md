# Changelog: 0.18.0

**Released:** 2027-01-02

## Added

- Operators can ask the AI for the achievements of any player, by name or UUID, also of someone who is offline: what they unlocked and when, the counts of the others and the score, in every realm. The tool is `achievement_get_player_progress`.
- The setting `alerts.unlocked` turns the unlock message off.
- `MCAchievementProvider#everyProgressOf` reads the progress of an account in every realm.

## Changed

- Your own progress shows when each achievement was unlocked.
- MCLibs 0.20.0 or newer is required. Update it first.

## Upgrading

Stop the server, replace the jar and start it.
