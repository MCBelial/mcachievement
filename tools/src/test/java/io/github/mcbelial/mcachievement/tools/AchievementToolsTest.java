package io.github.mcbelial.mcachievement.tools;

import io.github.mcbelial.mcachievement.api.model.Account;
import io.github.mcbelial.mcachievement.api.model.AccountTypes;
import io.github.mcbelial.mcachievement.api.model.Achievement;
import io.github.mcbelial.mcachievement.api.model.AchievementCategory;
import io.github.mcbelial.mcachievement.api.model.AchievementProgress;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The tools against an in-memory port, and the proxy against a stand-in for MCAgents'
 * {@code AITool} interface and {@code AIAccount} record.
 */
class AchievementToolsTest {

    /** Same shape as {@code io.github.mcpaimon.mcagents.tools.AITool}. */
    public interface FakeAITool {
        String getName();
        String getDescription();
        String getParametersJsonSchema();
        List<String> getCategories();
        CompletableFuture<String> execute(Map<String, Object> arguments, FakeAccount account);
    }

    /** Same accessors as MCAgents' {@code AIAccount}. */
    public record FakeAccount(String accountType, String accountUuid) {
    }

    private static final UUID OP = UUID.randomUUID();
    private static final UUID PLAYER = UUID.randomUUID();
    private static final UUID IDENTITY = UUID.randomUUID();

    /** One op and one ordinary player online; the ordinary player plays as an identity. */
    private static final class StubPort implements AchievementToolPort {
        final List<Account> awarded = new ArrayList<>();
        final Set<String> unlocked = new java.util.HashSet<>();

        @Override public boolean isReady() { return true; }
        @Override public boolean isOnlinePlayer(UUID uuid) { return OP.equals(uuid) || PLAYER.equals(uuid); }

        @Override
        public Optional<UUID> onlinePlayer(String name) {
            return "Steve".equalsIgnoreCase(name) ? Optional.of(PLAYER) : Optional.empty();
        }

        @Override public boolean hasPermission(UUID uuid, String permission) { return OP.equals(uuid); }

        @Override
        public CompletableFuture<Account> accountOf(UUID uuid) {
            return CompletableFuture.completedFuture(PLAYER.equals(uuid)
                    ? new Account(AccountTypes.IDENTITY, IDENTITY) : Account.player(uuid));
        }

        @Override
        public List<Achievement> definitions() {
            return List.of(
                    new Achievement("explorer", AchievementCategory.EXPLORATION, "Explorer", "Visit the Nether.",
                            "minecraft:compass", 10, false),
                    new Achievement("secret", AchievementCategory.SPECIAL, "Secret", "", "minecraft:paper", 50, true));
        }

        @Override
        public CompletableFuture<List<AchievementProgress>> progressOf(Account account) {
            return CompletableFuture.completedFuture(this.unlocked.contains("explorer")
                    ? List.of(AchievementProgress.locked(account, "explorer").unlockedAt(1, Instant.EPOCH))
                    : List.of());
        }

        @Override
        public CompletableFuture<Optional<AchievementProgress>> award(Account account, String id) {
            this.awarded.add(account);
            boolean fresh = this.unlocked.add(id);
            return CompletableFuture.completedFuture(fresh
                    ? Optional.of(AchievementProgress.locked(account, id).unlockedAt(1, Instant.EPOCH))
                    : Optional.empty());
        }
    }

    private static FakeAITool proxy(PluginTool tool) {
        return (FakeAITool) MCAgentsToolAdapter.createProxy(FakeAITool.class, tool);
    }

    @Test
    void theProxyRunsTheToolWithTheCallerItReadsOffTheAccount() {
        StubPort port = new StubPort();
        FakeAITool ai = proxy(new MyProgressTool(port));
        assertEquals("achievement_get_my_progress", ai.getName());
        assertEquals(List.of(AchievementTools.CATEGORY), ai.getCategories());
        port.unlocked.add("explorer");

        String answer = ai.execute(Map.of(), new FakeAccount("player", PLAYER.toString())).join();
        assertTrue(answer.startsWith("Your active identity unlocked:"), answer);
        assertTrue(answer.contains("Total score: 10."), answer);
    }

    @Test
    void theListNamesVisibleAchievementsAndOnlyCountsHiddenOnes() {
        String answer = new ListAchievementsTool(new StubPort()).execute(Map.of(), null).join();
        assertTrue(answer.contains("explorer"), answer);
        assertFalse(answer.contains("secret"), answer);
        assertTrue(answer.contains("1 hidden achievement."), answer);
    }

    @Test
    void progressIsRefusedToACallerThatIsNotAnOnlinePlayer() {
        String answer = new MyProgressTool(new StubPort())
                .execute(Map.of(), new ToolCaller("server", UUID.randomUUID().toString())).join();
        assertTrue(answer.startsWith("Error:"), answer);
    }

    @Test
    void awardingNeedsTheServerOrThePermission() {
        StubPort port = new StubPort();
        AwardAchievementTool tool = new AwardAchievementTool(port);
        Map<String, Object> args = Map.of("achievement_id", "explorer", "player", "Steve");

        assertTrue(tool.execute(args, new ToolCaller("player", PLAYER.toString())).join().startsWith("Error:"));
        assertTrue(port.awarded.isEmpty());

        String byOp = tool.execute(args, new ToolCaller("player", OP.toString())).join();
        assertEquals("Awarded 'explorer' to identity:" + IDENTITY + ".", byOp);

        String again = tool.execute(args, new ToolCaller("server", "x")).join();
        assertTrue(again.contains("already unlocked"), again);
    }

    @Test
    void awardingAnAccountDirectlyValidatesIt() {
        AwardAchievementTool tool = new AwardAchievementTool(new StubPort());
        ToolCaller server = new ToolCaller("server", "x");
        UUID clan = UUID.randomUUID();

        assertEquals("Awarded 'explorer' to clan:" + clan + ".", tool.execute(
                Map.of("achievement_id", "explorer", "account_type", "clan", "account_uuid", clan.toString()),
                server).join());
        assertTrue(tool.execute(Map.of("achievement_id", "explorer", "account_type", "Bad Type",
                "account_uuid", clan.toString()), server).join().startsWith("Error:"));
        assertTrue(tool.execute(Map.of("achievement_id", "nope", "player", "Steve"), server).join()
                .startsWith("Error: Unknown achievement"));
    }
}
