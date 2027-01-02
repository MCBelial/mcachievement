package io.github.mcbelial.mcachievement.common.registry;

import io.github.mcbelial.mcachievement.api.model.Achievement;
import io.github.mcbelial.mcachievement.api.model.AchievementCategory;
import io.github.mcbelial.mcachievement.api.model.TriggerType;

import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.TreeMap;

/**
 * The achievement definitions of the server, in memory.
 *
 * <p>A change replaces the whole map, so region threads read without a lock.
 */
public final class CachedAchievementRegistry {

    private volatile Map<String, Achievement> definitions = Map.of();

    /**
     * @param achievements the definitions to hold from the start
     */
    public CachedAchievementRegistry(final Collection<Achievement> achievements) {
        replaceAll(achievements);
    }

    /** @param achievements what the storage has now */
    public synchronized void replaceAll(final Collection<Achievement> achievements) {
        final Map<String, Achievement> next = new TreeMap<>();
        achievements.forEach(achievement -> next.put(achievement.id(), achievement));
        this.definitions = Collections.unmodifiableMap(next);
    }

    /** @param achievement a definition that was saved */
    public synchronized void put(final Achievement achievement) {
        final Map<String, Achievement> next = new TreeMap<>(this.definitions);
        next.put(achievement.id(), achievement);
        this.definitions = Collections.unmodifiableMap(next);
    }

    /** @param achievementId a definition that was deleted */
    public synchronized void remove(final String achievementId) {
        final Map<String, Achievement> next = new TreeMap<>(this.definitions);
        next.remove(achievementId);
        this.definitions = Collections.unmodifiableMap(next);
    }

    /** @return every definition, by id */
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

    /** @return the definitions that count what happened */
    public List<Achievement> triggeredBy(final TriggerType type, final String target) {
        return this.definitions.values().stream()
                .filter(achievement -> achievement.trigger().matches(type, target))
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
