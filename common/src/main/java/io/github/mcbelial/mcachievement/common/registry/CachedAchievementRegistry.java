package io.github.mcbelial.mcachievement.common.registry;

import io.github.mcbelial.mcachievement.api.model.Achievement;
import io.github.mcbelial.mcachievement.api.model.AchievementCategory;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * The achievement definitions of the server, in memory.
 *
 * <p>Definitions are fixed for the life of a server, so nothing here changes after
 * construction and region threads may read it at the same time.
 */
public final class CachedAchievementRegistry {

    private final Map<String, Achievement> definitions = new LinkedHashMap<>();

    /**
     * Creates a registry holding the given definitions.
     *
     * @param achievements the definitions to hold
     */
    public CachedAchievementRegistry(final List<Achievement> achievements) {
        achievements.forEach(achievement -> this.definitions.put(achievement.id(), achievement));
    }

    /** @return every definition, in configuration order */
    public List<Achievement> all() {
        return List.copyOf(this.definitions.values());
    }

    /** @return the definition with this id, or empty */
    public Optional<Achievement> find(final String achievementId) {
        return Optional.ofNullable(this.definitions.get(achievementId));
    }

    /** @return the definitions of one category */
    public List<Achievement> byCategory(final AchievementCategory category) {
        return this.definitions.values().stream()
                .filter(achievement -> achievement.category() == category)
                .toList();
    }

    /** @return the summed points of these ids, unknown ids count as zero */
    public int scoreOf(final Iterable<String> unlockedAchievementIds) {
        int total = 0;
        for (final String id : unlockedAchievementIds) {
            total += find(id).map(Achievement::points).orElse(0);
        }
        return total;
    }
}
