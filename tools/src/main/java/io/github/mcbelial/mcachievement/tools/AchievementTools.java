package io.github.mcbelial.mcachievement.tools;

import io.github.mcengine.mclibs.api.agent.AgentTool;

import java.util.List;

/**
 * The MCAchievement tool set and the MCAgents category it is filed under.
 */
public final class AchievementTools {

    /** The MCAgents category id every MCAchievement tool belongs to. */
    public static final String CATEGORY = "achievement";

    /** The category description MCAgents shows the AI when it picks categories. */
    public static final String CATEGORY_DESCRIPTION =
            "MCAchievement: the server's achievements and progress, and creating, changing, awarding and "
                    + "rewarding them when permitted.";

    private static final String ID = "\"id\":{\"type\":\"string\",\"description\":"
            + "\"The achievement id: lower case letters, digits, underscores.\"}";

    private static final String TARGET = "\"player\":{\"type\":\"string\",\"description\":\"An online player's name.\"},"
            + "\"account_type\":{\"type\":\"string\",\"description\":\"Instead of player, such as clan.\"},"
            + "\"account_uuid\":{\"type\":\"string\",\"description\":\"Instead of player.\"}";

    private static final String FIELDS = ID + ","
            + "\"name\":{\"type\":\"string\"},\"description\":{\"type\":\"string\"},"
            + "\"category\":{\"type\":\"string\",\"enum\":"
            + "[\"progression\",\"exploration\",\"combat\",\"gathering\",\"special\"]},"
            + "\"icon\":{\"type\":\"string\",\"description\":\"An item id.\"},"
            + "\"points\":{\"type\":\"integer\"},\"hidden\":{\"type\":\"boolean\"},"
            + "\"trigger\":{\"type\":\"string\",\"enum\":[\"kill\",\"break\",\"craft\",\"fish\",\"join\",\"manual\"]},"
            + "\"target\":{\"type\":\"string\",\"description\":\"The entity, block or item, such as zombie. "
            + "Empty for any.\"},"
            + "\"count\":{\"type\":\"integer\",\"description\":\"How often the trigger has to happen.\"},"
            + "\"rewards\":{\"type\":\"array\",\"description\":\"Replaces the rewards. Find the tools with "
            + "achievement_list_rewards and their arguments with achievement_reward_schema.\",\"items\":"
            + "{\"type\":\"object\",\"properties\":{\"tool\":{\"type\":\"string\"},\"arguments\":{\"type\":\"object\"}},"
            + "\"required\":[\"tool\",\"arguments\"]}}";

    private AchievementTools() {
    }

    /**
     * Builds every MCAchievement tool over one view.
     *
     * @param port the view the tools work through
     * @return the tools, in a stable order
     */
    public static List<AgentTool> create(AchievementToolPort port) {
        return List.of(
                new ActionTool(port, "list", "achievement_list",
                        "Lists this server's achievements (MCAchievement): id, category, points, name and description.",
                        schema("", ""), false),
                new ActionTool(port, "progress", "achievement_get_my_progress",
                        "Reads your own achievement progress, unlocked achievements and score.", schema("", ""), false),
                new ActionTool(port, "info", "achievement_info",
                        "Shows one achievement: trigger, count, your progress and, for editors, its rewards.",
                        schema(ID, "\"id\""), false),
                new ActionTool(port, "create", "achievement_create",
                        "Creates an achievement. The trigger defaults to manual and the count to 1. "
                                + "An unlock gives only what rewards names, so set it when the person wants something given.",
                        schema(FIELDS, "\"id\""), true),
                new ActionTool(port, "edit", "achievement_edit",
                        "Changes the given fields of an achievement. The id cannot change.",
                        schema(FIELDS, "\"id\""), true),
                new ActionTool(port, "delete", "achievement_delete",
                        "Deletes an achievement and everyone's progress with it.", schema(ID, "\"id\""), true),
                new ActionTool(port, "award", "achievement_award",
                        "Awards an achievement to an online player or an account, which also gives its rewards.",
                        schema(ID + "," + TARGET, "\"id\""), true),
                new ActionTool(port, "revoke", "achievement_revoke",
                        "Takes an achievement back from a player or an account and resets its count.",
                        schema(ID + "," + TARGET, "\"id\""), true),
                new ActionTool(port, "retry", "achievement_reward_retry",
                        "Runs the rewards of an unlocked achievement again, such as after one failed.",
                        schema(ID + "," + TARGET, "\"id\""), true),
                new ActionTool(port, "rewards", "achievement_list_rewards",
                        "Lists the tools other plugins offer as achievement rewards, one line each.",
                        schema("", ""), false),
                new ActionTool(port, "reward_schema", "achievement_reward_schema",
                        "Shows the arguments of one reward tool.",
                        schema("\"tool\":{\"type\":\"string\"}", "\"tool\""), false));
    }

    private static String schema(String properties, String required) {
        return "{\"type\":\"object\",\"properties\":{" + properties + "},\"required\":[" + required + "]}";
    }
}
