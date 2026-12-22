package io.github.mcbelial.mcachievement.tools;

import io.github.mcbelial.mcachievement.api.model.Achievement;
import io.github.mcengine.mclibs.api.agent.AgentTool;
import io.github.mcengine.mclibs.api.agent.ToolCaller;

import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;

/**
 * {@code achievement_list} — lists the server's achievements. Read-only, open to any
 * caller; hidden achievements are counted but never named.
 */
public final class ListAchievementsTool implements AgentTool {

    private final AchievementToolPort port;

    /**
     * @param port the view the tool reads through
     */
    public ListAchievementsTool(AchievementToolPort port) {
        this.port = port;
    }

    @Override
    public String getName() {
        return "achievement_list";
    }

    @Override
    public String getDescription() {
        return "Lists this server's achievements (MCAchievement): id, category, name, description and points. "
                + "Hidden achievements are only counted, never named.";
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
        return "mcbelial.mcachievement.tool.achievement_list";
    }

    @Override
    public CompletableFuture<String> execute(Map<String, Object> arguments, ToolCaller caller) {
        if (!this.port.isReady()) {
            return CompletableFuture.completedFuture("Error: MCAchievement is not running right now.");
        }
        List<Achievement> all = this.port.definitions();
        if (all.isEmpty()) {
            return CompletableFuture.completedFuture("This server has no achievements.");
        }
        StringBuilder out = new StringBuilder("Achievements:");
        long hidden = 0;
        for (Achievement achievement : all) {
            if (achievement.hidden()) {
                hidden++;
                continue;
            }
            out.append("\n- ").append(achievement.id()).append(" (").append(achievement.category().getCode())
                    .append(", ").append(achievement.points()).append(" points): ").append(achievement.nameKey());
            if (!achievement.descriptionKey().isBlank()) {
                out.append(" — ").append(achievement.descriptionKey());
            }
        }
        if (hidden > 0) {
            out.append("\nPlus ").append(hidden).append(" hidden achievement").append(hidden == 1 ? "" : "s").append('.');
        }
        return CompletableFuture.completedFuture(out.toString());
    }
}
