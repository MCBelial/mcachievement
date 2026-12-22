package io.github.mcbelial.mcachievement.tools;

import io.github.mcbelial.mcachievement.api.model.Achievement;
import io.github.mcbelial.mcachievement.api.model.AchievementProgress;
import io.github.mcengine.mclibs.api.account.Account;
import io.github.mcengine.mclibs.api.agent.AgentTool;
import io.github.mcengine.mclibs.api.agent.ToolCaller;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

/**
 * {@code achievement_get_my_progress} — the calling player's own unlocked achievements and
 * score. Read-only, and only ever the caller's own player account.
 */
public final class MyProgressTool implements AgentTool {

    private final AchievementToolPort port;

    /**
     * @param port the view the tool reads through
     */
    public MyProgressTool(AchievementToolPort port) {
        this.port = port;
    }

    @Override
    public String getName() {
        return "achievement_get_my_progress";
    }

    @Override
    public String getDescription() {
        return "Gets the calling player's own achievements (MCAchievement): which they have unlocked, when, and "
                + "their total score. "
                + "It cannot read another player's progress.";
    }

    @Override
    public String getParametersJsonSchema() {
        return "{\"type\": \"object\", \"properties\": {}, \"required\": []}";
    }

    @Override
    public List<String> getCategories() {
        return List.of(AchievementTools.CATEGORY);
    }

    @Override
    public String getPermission() {
        return "mcbelial.mcachievement.tool.achievement_get_my_progress";
    }

    @Override
    public CompletableFuture<String> execute(Map<String, Object> arguments, ToolCaller caller) {
        if (!this.port.isReady()) {
            return CompletableFuture.completedFuture("Error: MCAchievement is not running right now.");
        }
        Optional<UUID> player = caller.playerUuid();
        if (player.isEmpty() || !this.port.isOnlinePlayer(player.get())) {
            return CompletableFuture.completedFuture(
                    "Error: Your achievements are only available to an in-game player.");
        }
        try {
            return this.port.progressOf(Account.player(player.get()))
                    .thenApply(this::describe)
                    .exceptionally(failure -> "Error: Could not read your achievements right now. Try again later.");
        } catch (RuntimeException failure) {
            return CompletableFuture.completedFuture(
                    "Error: Could not read your achievements right now. Try again later.");
        }
    }

    private String describe(List<AchievementProgress> records) {
        List<AchievementProgress> unlocked = records.stream().filter(AchievementProgress::isUnlocked).toList();
        if (unlocked.isEmpty()) {
            return "You have not unlocked any achievements yet.";
        }
        Map<String, Achievement> byId = new HashMap<>();
        for (Achievement achievement : this.port.definitions()) {
            byId.put(achievement.id(), achievement);
        }
        int score = 0;
        StringBuilder out = new StringBuilder("You unlocked:");
        for (AchievementProgress record : unlocked) {
            Achievement definition = byId.get(record.achievementId());
            int points = definition == null ? 0 : definition.points();
            score += points;
            out.append("\n- ").append(definition == null ? record.achievementId() : definition.nameKey())
                    .append(" (").append(record.achievementId()).append(", ").append(points).append(" points")
                    .append(record.unlockedAt().map(when -> ", " + when).orElse("")).append(')');
        }
        return out.append("\nTotal score: ").append(score).append('.').toString();
    }
}
