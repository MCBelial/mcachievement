package io.github.mcbelial.mcachievement.api.registry;

import io.github.mcbelial.mcachievement.api.model.Achievement;
import io.github.mcbelial.mcachievement.api.model.AchievementCategory;

import java.util.List;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;

/**
 * Reads the set of achievement definitions known to the server.
 *
 * <p>Definitions are loaded once and then served from memory, so the reads that matter
 * are synchronous. The one asynchronous method is {@link #load()}, which a caller issues
 * once during startup rather than per query.
 */
public interface AchievementRegistry {

    /**
     * Loads every definition into memory. Safe to call more than once; the second and
     * later calls complete immediately with what is already loaded.
     *
     * @return a future completing when the registry is populated
     */
    CompletableFuture<List<Achievement>> load();

    /**
     * Returns every loaded definition.
     *
     * @return an immutable snapshot, empty before {@link #load()} completes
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
