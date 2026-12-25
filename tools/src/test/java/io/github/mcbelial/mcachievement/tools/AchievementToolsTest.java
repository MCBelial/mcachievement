package io.github.mcbelial.mcachievement.tools;

import io.github.mcbelial.mcachievement.api.model.Achievement;
import io.github.mcbelial.mcachievement.api.model.AchievementCategory;
import io.github.mcbelial.mcachievement.api.model.AchievementProgress;
import io.github.mcengine.mclibs.api.account.Account;
import io.github.mcengine.mclibs.api.agent.AgentTool;
import io.github.mcengine.mclibs.api.agent.ToolCaller;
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
 * The tools against an in-memory port.
 */
class AchievementToolsTest {

    private static final UUID OP = UUID.randomUUID();
    private static final UUID PLAYER = UUID.randomUUID();

    /** One op and one ordinary player online. */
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

    @Test
    void progressListsTheCallersOwnAchievementsAndScore() {
        StubPort port = new StubPort();
        port.unlocked.add("explorer");

        String answer = new MyProgressTool(port).execute(Map.of(), ToolCaller.player(PLAYER)).join();

        assertTrue(answer.startsWith("You unlocked:"), answer);
        assertTrue(answer.contains("Total score: 10."), answer);
    }

    @Test
    void theListNamesVisibleAchievementsAndOnlyCountsHiddenOnes() {
        String answer = new ListAchievementsTool(new StubPort()).execute(Map.of(), ToolCaller.SERVER).join();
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
    void onlyAwardingNeedsAConfirmation() {
        assertEquals(List.of("achievement_award"), AchievementTools.create(new StubPort()).stream()
                .filter(AgentTool::needsConfirmation).map(AgentTool::getName).toList());
    }

    @Test
    void awardingNeedsTheServerOrThePermission() {
        StubPort port = new StubPort();
        AwardAchievementTool tool = new AwardAchievementTool(port);
        Map<String, Object> args = Map.of("achievement_id", "explorer", "player", "Steve");

        assertTrue(tool.execute(args, new ToolCaller("player", PLAYER.toString())).join().startsWith("Error:"));
        assertTrue(port.awarded.isEmpty());

        String byOp = tool.execute(args, new ToolCaller("player", OP.toString())).join();
        assertEquals("Awarded 'explorer' to player:" + PLAYER + ".", byOp);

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
