package io.github.mcbelial.mcachievement.common;

import io.github.mcbelial.mcachievement.api.model.Achievement;
import io.github.mcbelial.mcachievement.api.model.TriggerType;
import io.github.mcbelial.mcachievement.api.storage.AchievementStore;
import io.github.mcbelial.mcachievement.common.actions.AchievementActions;
import io.github.mcbelial.mcachievement.common.actions.ServerView;
import io.github.mcbelial.mcachievement.common.cache.AchievementCache;
import io.github.mcbelial.mcachievement.common.registry.CachedAchievementRegistry;
import io.github.mcengine.mclibs.api.account.Account;
import io.github.mcengine.mclibs.api.account.PlayerScopes;
import io.github.mcengine.mclibs.api.agent.AgentCredential;
import io.github.mcengine.mclibs.api.agent.AgentReply;
import io.github.mcengine.mclibs.api.agent.AgentRequest;
import io.github.mcengine.mclibs.api.agent.AgentService;
import io.github.mcengine.mclibs.api.agent.AgentTool;
import io.github.mcengine.mclibs.api.agent.Modality;
import io.github.mcengine.mclibs.api.agent.PromptLibrary;
import io.github.mcengine.mclibs.api.agent.ToolCaller;
import io.github.mcengine.mclibs.common.log.PluginLog;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.time.Clock;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TriggersAndRewardsTest {

    private final Account player = Account.player(UUID.randomUUID());
    private final List<String> written = new ArrayList<>();
    private final List<Map<String, Object>> rewarded = new ArrayList<>();
    private volatile UUID realm;

    @TempDir
    Path folder;

    private AchievementStore sqlite() {
        return AchievementStorage.open(AchievementStorage.Backend.SQLITE, this.folder.resolve("test.db"));
    }

    private MCAchievementProvider provider(final PlayerScopes scopes, final AgentService agents) {
        final AchievementStore store = sqlite();
        final PluginLog log = PluginLog.to(entry -> this.written.add(entry.type()));
        return Fixtures.provider(new CachedAchievementRegistry(List.of()), new AchievementCache(store), store,
                Clock.systemUTC(), () -> scopes, () -> Optional.ofNullable(agents), log);
    }

    private void zombie(final MCAchievementProvider provider) {
        provider.count(this.player, TriggerType.KILL, "zombie", 1).join();
    }

    private int stored() {
        return sqlite().loadProgress(this.player).join().size();
    }

    @Test
    void countsInMemoryUnlocksAtTheGoalAndRewardsOnce() {
        final MCAchievementProvider provider = provider(null, agents());
        provider.save(Fixtures.rewarded("zombies")).join();

        provider.count(this.player, TriggerType.KILL, "pig", 1).join();
        zombie(provider);
        assertEquals(0, stored(), "a count is not written on the kill");
        provider.flush().join();
        assertEquals(1, stored());
        zombie(provider);
        zombie(provider);

        assertTrue(provider.progressOf(this.player, "zombies").join().orElseThrow().isUnlocked());
        assertEquals(List.of(Map.<String, Object>of("player", "Steve", "title", "slayer")), this.rewarded);
        assertEquals(List.of("achievement.progress", "achievement.unlocked", "achievement.reward_granted"),
                this.written);
        // Another start reads the definition and the unlock back.
        final MCAchievementProvider again = provider(null, agents());
        again.reload().join();
        assertEquals(List.of(Fixtures.rewarded("zombies")), again.definitions());
        assertEquals(5, again.scoreOf(this.player).join());
    }

    @Test
    void aMissingRewardToolIsLogged() {
        final MCAchievementProvider provider = provider(null, null);
        provider.save(Fixtures.rewarded("zombies")).join();

        Fixtures.WARNINGS.clear();
        Fixtures.MESSAGES.clear();

        provider.award(this.player, "zombies").join();

        assertEquals(List.of("achievement.unlocked", "achievement.reward_failed"), this.written);
        assertEquals(List.of("Achievement unlocked: Zombie slayer"), Fixtures.MESSAGES);
        assertTrue(Fixtures.WARNINGS.getFirst().startsWith(
                "The reward title_give of 'zombies' failed for Steve. Error: No reward tool"), Fixtures.WARNINGS.toString());
    }

    @Test
    void eachRealmCountsOnItsOwn() {
        final MCAchievementProvider provider = provider(uuid -> Optional.ofNullable(this.realm), agents());
        provider.save(Fixtures.rewarded("zombies")).join();

        assertTrue(provider.award(this.player, "zombies").join().isEmpty(), "the realm is not known");
        this.realm = new UUID(0, 1);
        assertTrue(provider.award(this.player, "zombies").join().isPresent());
        this.realm = new UUID(0, 2);
        assertTrue(provider.unlockedOf(this.player).join().isEmpty());
        zombie(provider);
        this.realm = new UUID(0, 1);
        assertTrue(provider.revoke(this.player, "zombies").join());
        this.realm = new UUID(0, 2);
        provider.flush().join();

        assertEquals(1, provider.progressOf(this.player).join().getFirst().count());
        assertEquals(1, stored());
        this.realm = null;
        assertTrue(provider.progressOf(this.player).join().isEmpty(), "the realm of an offline player is not known");
        assertEquals(1, provider.everyProgressOf(this.player).join().getFirst().count());
    }

    @Test
    void deletingAnAchievementDropsItsProgress() {
        final MCAchievementProvider provider = provider(null, agents());
        provider.save(Fixtures.rewarded("zombies")).join();
        zombie(provider);

        assertTrue(provider.delete("zombies").join());
        provider.flush().join();

        assertEquals(0, stored());
    }

    @Test
    void createsAndEditsWithARewardTheCallerMayUse() {
        final MCAchievementProvider provider = provider(null, agents());
        final UUID editor = UUID.randomUUID();
        final AchievementActions actions = new AchievementActions(provider, new ServerView() {
            @Override
            public Optional<UUID> onlinePlayer(final String name) {
                return Optional.empty();
            }

            @Override
            public boolean hasPermission(final UUID uuid, final String permission) {
                return !permission.equals("title.give");
            }

            @Override
            public boolean isTarget(final TriggerType type, final String target) {
                return target.equals("zombie");
            }
        }, () -> Optional.of(agents()));
        final Map<String, Object> create = Map.of("id", "zombies", "name", "Zombie slayer", "trigger", "kill",
                "target", "minecraft:zombie", "count", 100.0,
                "rewards", List.of(Map.of("tool", "title_give", "arguments", Map.of("player", "{player}", "title", "slayer"))));

        final String refused = actions.run("create", ToolCaller.player(editor), create).join();
        assertTrue(refused.startsWith("Error: You need the permission title.give"), refused);
        for (final Map<String, Object> wrong : List.<Map<String, Object>>of(Map.of("player", "{player}"),
                Map.of("player", "Steve", "title", "slayer"),
                Map.of("player", "{player}", "title", "slayer", "name", "x"))) {
            final String answer = actions.run("create", ToolCaller.SERVER, Map.of("id", "zombies",
                    "rewards", List.of(Map.of("tool", "title_give", "arguments", wrong)))).join();
            assertTrue(answer.startsWith("Error: The reward title_give "), answer);
        }
        assertEquals("Created zombies.\nTrigger: kill zombie, count 100\nReward: title_give {player={player}, title=slayer}",
                actions.run("create", ToolCaller.SERVER, create).join().replace("{title=slayer, player={player}}",
                        "{player={player}, title=slayer}"));
        assertTrue(actions.run("edit", ToolCaller.player(editor), Map.of("id", "zombies", "name", "Slayer")).join()
                .startsWith("Changed zombies."));
        assertTrue(actions.run("edit", ToolCaller.player(editor), Map.of("id", "zombies", "count", "1"))
                .join().startsWith("Error:"));

        final Achievement saved = provider.definition("zombies").orElseThrow();
        assertEquals("Slayer", saved.name());
        assertEquals(100, saved.goal());
        assertTrue(actions.run("rewards", ToolCaller.SERVER, Map.of()).join().endsWith("- title_give: Gives a title."));
        assertTrue(actions.run("create", ToolCaller.SERVER, Map.of("id", "Bad Id")).join().startsWith("Error:"));
    }

    @Test
    void describesEveryChangeOfTheStorage() {
        assertEquals(null, AchievementLogEntries.describe("saveProgress", new Object[] {this.player, List.of()}, null));
        final PluginLog log = PluginLog.to(entry -> this.written.add(entry.type()));
        log.record(AchievementLogEntries.describe("saveDefinition", new Object[] {Fixtures.rewarded("a")}, null));
        log.record(AchievementLogEntries.describe("deleteDefinition", new Object[] {"a"}, null));
        log.record(AchievementLogEntries.describe("deleteProgress", new Object[] {this.player, "a", ""}, null));
        assertEquals(List.of("achievement.definition_saved", "achievement.definition_deleted", "achievement.revoked"),
                this.written);
    }

    private AgentService agents() {
        final AgentTool title = new AgentTool() {
            @Override
            public String getName() {
                return "title_give";
            }

            @Override
            public String getDescription() {
                return "Gives a title. Longer words follow.";
            }

            @Override
            public String getParametersJsonSchema() {
                return "{\"type\":\"object\",\"properties\":{\"player\":{},\"title\":{}},"
                        + "\"required\":[\"player\",\"title\"]}";
            }

            @Override
            public List<String> getCategories() {
                return List.of(AgentTool.REWARD_CATEGORY);
            }

            @Override
            public String getPermission() {
                return "title.give";
            }

            @Override
            public CompletableFuture<String> execute(final Map<String, Object> arguments, final ToolCaller caller) {
                TriggersAndRewardsTest.this.rewarded.add(arguments);
                return CompletableFuture.completedFuture("Given.");
            }
        };
        return new AgentService() {
            @Override
            public Optional<AgentTool> tool(final String name) {
                return name.equals("title_give") ? Optional.of(title) : Optional.empty();
            }

            @Override
            public List<AgentTool> tools(final String category) {
                return List.of(title);
            }

            @Override
            public String model(final Modality modality) {
                return "";
            }

            @Override
            public String token() {
                return "";
            }

            @Override
            public String url() {
                return "";
            }

            @Override
            public void registerCategory(final String id, final String description) {
            }

            @Override
            public void registerTool(final AgentTool tool) {
            }

            @Override
            public CompletableFuture<Optional<AgentCredential>> resolveCredential(final ToolCaller caller) {
                return CompletableFuture.completedFuture(Optional.empty());
            }

            @Override
            public CompletableFuture<AgentReply> send(final AgentRequest request) {
                return CompletableFuture.failedFuture(new UnsupportedOperationException());
            }

            @Override
            public CompletableFuture<Void> log(
                    final ToolCaller caller, final String model, final String transcript, final int tokens) {
                return CompletableFuture.completedFuture(null);
            }

            @Override
            public PromptLibrary prompts() {
                return null;
            }
        };
    }
}
