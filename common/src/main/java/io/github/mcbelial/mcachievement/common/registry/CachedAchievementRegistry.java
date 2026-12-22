package io.github.mcbelial.mcachievement.common.registry;

import io.github.mcbelial.mcachievement.api.model.Achievement;
import io.github.mcbelial.mcachievement.api.model.AchievementCategory;
import io.github.mcbelial.mcachievement.api.registry.AchievementRegistry;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Answers every read of the achievement definitions from memory, in configuration order.
 *
 * <p>Definitions are fixed for the life of a server, so nothing here changes after
 * construction and region threads may read it at the same time.
 */
public final class CachedAchievementRegistry implements AchievementRegistry {

    private final Map<String, Achievement> definitions = new LinkedHashMap<>();

    /**
     * Creates a registry holding the given definitions.
     *
     * @param achievements the definitions to hold
     */
    public CachedAchievementRegistry(final List<Achievement> achievements) {
        achievements.forEach(achievement -> this.definitions.put(achievement.id(), achievement));
    }

    @Override
    public List<Achievement> all() {
        return List.copyOf(this.definitions.values());
    }

    @Override
    public Optional<Achievement> find(final String achievementId) {
        return Optional.ofNullable(this.definitions.get(achievementId));
    }

    @Override
    public List<Achievement> byCategory(final AchievementCategory category) {
        return this.definitions.values().stream()
                .filter(achievement -> achievement.category() == category)
                .toList();
    }

    @Override
    public int scoreOf(final Iterable<String> unlockedAchievementIds) {
        int total = 0;
        for (final String id : unlockedAchievementIds) {
            total += find(id).map(Achievement::points).orElse(0);
        }
        return total;
    }
}
