package io.github.mcbelial.mcachievement.tools;

import io.github.mcengine.mclibs.api.agent.AgentTool;
import io.github.mcengine.mclibs.api.agent.ToolCaller;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AchievementToolsTest {

    /** Only the server is allowed. */
    private final List<AgentTool> tools = AchievementTools.create(new AchievementToolPort() {
        @Override
        public boolean isReady() {
            return true;
        }

        @Override
        public boolean isAllowed(ToolCaller caller, String permission) {
            return caller.isServer();
        }

        @Override
        public CompletableFuture<String> run(String action, ToolCaller caller, Map<String, Object> arguments) {
            return CompletableFuture.completedFuture(action);
        }
    });

    @Test
    void everyToolHasItsOwnNodeAndRefusesWhoLacksIt() {
        ToolCaller player = ToolCaller.player(UUID.randomUUID());
        for (AgentTool tool : this.tools) {
            assertEquals("mcbelial.mcachievement.tool." + tool.getName(), tool.getPermission());
            assertTrue(tool.execute(Map.of(), player).join().startsWith("Error:"), tool.getName());
            assertTrue(!tool.execute(Map.of(), ToolCaller.SERVER).join().startsWith("Error:"), tool.getName());
        }
        assertEquals(this.tools.size(), this.tools.stream().map(AgentTool::getName).distinct().count());
    }

    @Test
    void onlyAwardingCanBeAReward() {
        assertEquals(List.of("achievement_award"), this.tools.stream()
                .filter(tool -> tool.getCategories().contains(AgentTool.REWARD_CATEGORY))
                .map(AgentTool::getName).toList());
    }

    @Test
    void whatChangesDataNeedsAConfirmation() {
        assertEquals(List.of("achievement_create", "achievement_edit", "achievement_delete", "achievement_award",
                        "achievement_revoke", "achievement_reward_retry"),
                this.tools.stream().filter(AgentTool::needsConfirmation).map(AgentTool::getName).toList());
    }
}
