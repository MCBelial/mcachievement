package io.github.mcbelial.mcachievement.tools;

import io.github.mcengine.mclibs.api.agent.AgentTool;
import org.junit.jupiter.api.Test;

import java.util.Map;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Locks the permission node of every tool: server owners grant and deny them by name.
 */
class ToolPermissionTest {

    @Test
    void everyToolKeepsItsNode() {
        assertEquals(Map.of(
                "achievement_list", "mcbelial.mcachievement.tool.achievement_list",
                "achievement_get_my_progress", "mcbelial.mcachievement.tool.achievement_get_my_progress",
                "achievement_award", "mcbelial.mcachievement.agent.award"),
                AchievementTools.create(null).stream()
                        .collect(Collectors.toMap(AgentTool::getName, AgentTool::getPermission)));
    }
}
