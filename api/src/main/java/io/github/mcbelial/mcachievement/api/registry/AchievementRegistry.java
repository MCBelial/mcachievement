package io.github.mcbelial.mcachievement.api.registry;

import io.github.mcbelial.mcachievement.api.model.Achievement;
import io.github.mcbelial.mcachievement.api.model.AchievementCategory;

import java.util.List;
import java.util.Optional;

/**
 * Reads the set of achievement definitions known to the server.
 *
 * <p>Definitions are read from the configuration once and served from memory, so every
 * read is synchronous.
 */
public interface AchievementRegistry {

    /**
     * Returns every loaded definition.
     *
     * @return an immutable snapshot, in configuration order
     */
    List<Achievement> all();

    /**
     * Looks up one definition by its identifier.
     *
     * @param achievementId the identifier to find
     * @return the definition, or empty when unknown
     */
    Optional<Achievement> find(String achievementId);

    /**
     * Returns every loaded definition in one category.
     *
     * @param category the category to filter by
     * @return an immutable snapshot, empty when nothing matches
     */
    List<Achievement> byCategory(AchievementCategory category);

    /**
     * Returns the total score a player has earned from unlocked achievements.
     *
     * <p>Computed from the loaded definitions, so it never touches storage.
     *
     * @param unlockedAchievementIds the identifiers the player has unlocked
     * @return the summed score, {@code 0} when nothing is unlocked
     */
    int scoreOf(Iterable<String> unlockedAchievementIds);
}
