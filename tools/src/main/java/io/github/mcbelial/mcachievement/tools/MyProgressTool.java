package io.github.mcbelial.mcachievement.tools;

import io.github.mcbelial.mcachievement.api.model.Account;
import io.github.mcbelial.mcachievement.api.model.AccountTypes;
import io.github.mcbelial.mcachievement.api.model.Achievement;
import io.github.mcbelial.mcachievement.api.model.AchievementProgress;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

/**
 * {@code achievement_get_my_progress} — the calling player's own unlocked achievements and
 * score. Read-only, and only ever the caller's own account: their active MCIdentity
 * identity when MCIdentity is installed, the player otherwise.
 */
public final class MyProgressTool implements PluginTool {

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
                + "their total score. Progress belongs to their active identity when MCIdentity is installed. "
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
    public CompletableFuture<String> execute(Map<String, Object> arguments, ToolCaller caller) {
        if (!this.port.isReady()) {
            return CompletableFuture.completedFuture("Error: MCAchievement is not running right now.");
        }
        Optional<UUID> player = caller == null ? Optional.empty() : caller.playerUuid();
        if (player.isEmpty() || !this.port.isOnlinePlayer(player.get())) {
            return CompletableFuture.completedFuture(
                    "Error: Your achievements are only available to an in-game player.");
        }
        try {
            return this.port.accountOf(player.get())
                    .thenCompose(account -> this.port.progressOf(account)
                            .thenApply(records -> describe(account, records)))
                    .exceptionally(failure -> "Error: Could not read your achievements right now. Try again later.");
        } catch (RuntimeException failure) {
            return CompletableFuture.completedFuture(
                    "Error: Could not read your achievements right now. Try again later.");
        }
    }

    private String describe(Account account, List<AchievementProgress> records) {
        List<AchievementProgress> unlocked = records.stream().filter(AchievementProgress::isUnlocked).toList();
        boolean identity = AccountTypes.IDENTITY.equals(account.type());
        if (unlocked.isEmpty()) {
            return identity ? "Your active identity has not unlocked any achievements yet."
                    : "You have not unlocked any achievements yet.";
        }
        Map<String, Achievement> byId = new HashMap<>();
        for (Achievement achievement : this.port.definitions()) {
            byId.put(achievement.id(), achievement);
        }
        int score = 0;
        StringBuilder out = new StringBuilder(identity ? "Your active identity unlocked:" : "You unlocked:");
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
