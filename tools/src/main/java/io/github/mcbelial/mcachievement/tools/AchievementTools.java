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
            "MCAchievement: the server's achievements, the caller's own progress and score, "
                    + "and awarding an achievement when permitted.";

    /** The permission a player needs before an agent acting for them may award. */
    public static final String AWARD_PERMISSION = "mcbelial.mcachievement.agent.award";

    private AchievementTools() {
    }

    /**
     * Builds every MCAchievement tool over one view.
     *
     * @param port the view the tools work through
     * @return the tools, in a stable order
     */
    public static List<AgentTool> create(AchievementToolPort port) {
        return List.of(new ListAchievementsTool(port), new MyProgressTool(port), new AwardAchievementTool(port));
    }
}
