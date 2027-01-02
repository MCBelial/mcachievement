package io.github.mcbelial.mcachievement.common;

import io.github.mcbelial.mcachievement.api.model.Achievement;
import io.github.mcbelial.mcachievement.api.model.AchievementCategory;
import io.github.mcbelial.mcachievement.api.model.Reward;
import io.github.mcbelial.mcachievement.api.model.Trigger;
import io.github.mcbelial.mcachievement.api.model.TriggerType;
import io.github.mcbelial.mcachievement.api.storage.AchievementStore;
import io.github.mcbelial.mcachievement.common.cache.AchievementCache;
import io.github.mcbelial.mcachievement.common.registry.CachedAchievementRegistry;
import io.github.mcengine.mclibs.api.account.PlayerScopes;
import io.github.mcengine.mclibs.api.agent.AgentService;
import io.github.mcengine.mclibs.common.log.PluginLog;

import java.time.Clock;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Supplier;

/** Definitions and a provider over any store, for the tests. */
public final class Fixtures {

    /** What a provider of these fixtures warned the operator and told players. */
    static final List<String> WARNINGS = new CopyOnWriteArrayList<>();
    static final List<String> MESSAGES = new CopyOnWriteArrayList<>();

    private Fixtures() {
    }

    /** {@return an achievement awarded by hand} */
    public static Achievement achievement(final String id, final int points) {
        return new Achievement(id, AchievementCategory.SPECIAL, id, "", "minecraft:paper", points, false,
                Trigger.MANUAL, 1, List.of());
    }

    /** {@return one for two zombies, with a title as reward} */
    public static Achievement rewarded(final String id) {
        return new Achievement(id, AchievementCategory.COMBAT, "Zombie slayer", "", "minecraft:paper", 5, false,
                new Trigger(TriggerType.KILL, "zombie"), 2,
                List.of(new Reward("title_give", Map.of("player", "{player}", "title", "slayer"))));
    }

    static MCAchievementProvider provider(
            final CachedAchievementRegistry registry,
            final AchievementCache cache,
            final AchievementStore store,
            final Clock clock) {

        return provider(registry, cache, store, clock, () -> null, Optional::empty,
                PluginLog.to(entry -> { }));
    }

    static MCAchievementProvider provider(
            final CachedAchievementRegistry registry,
            final AchievementCache cache,
            final AchievementStore store,
            final Clock clock,
            final Supplier<PlayerScopes> playerScopes,
            final Supplier<Optional<AgentService>> agents,
            final PluginLog log) {

        final AccountScopes scopes = new AccountScopes(playerScopes);
        final ScopedProgress progress = new ScopedProgress(scopes, cache);
        final RewardRunner rewards = new RewardRunner(agents, (UUID uuid) -> Optional.of("Steve"), log, WARNINGS::add);
        final AchievementAwards awards = new AchievementAwards(registry, cache, scopes, rewards, clock, log,
                (account, text) -> MESSAGES.add(text));
        return new MCAchievementProvider(registry, cache, progress, new UnlockedAchievements(registry, progress),
                awards, new TriggerCounter(registry, cache, scopes, awards, clock, log),
                new AchievementDefinitions(store, registry, cache),
                new AchievementRevocation(store, cache, scopes), rewards);
    }
}
