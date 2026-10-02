package io.github.mcbelial.mcachievement.api;

import io.github.mcbelial.mcachievement.api.model.Achievement;
import io.github.mcbelial.mcachievement.api.model.AchievementProgress;
import io.github.mcbelial.mcachievement.api.registry.AchievementRegistry;

import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

/**
 * The entry point third-party plugins use to read and award achievements.
 *
 * <p><strong>This module contains no code that acts on its own.</strong> It is contracts
 * only — interfaces, records, an enum, and an abstract class. Nothing here loads, listens,
 * schedules, or holds mutable state, so importing it can never start anything as a side
 * effect. A consumer obtains an instance from the plugin's own service registration; this
 * file defines the shape of that instance and nothing more.
 *
 * <p><strong>Every operation that could touch storage returns a
 * {@link CompletableFuture}.</strong> Reads that are served entirely from the RAM cache
 * complete immediately, and a caller may use {@link CompletableFuture#join()} on those
 * without risking a stall — but the contract does not guarantee a future is already
 * complete, so a caller on a game thread must compose rather than wait. See
 * {@code .agents/rules/async-and-threading.md}.
 */
public interface MCAchievementProvider {

    /**
     * Returns the definition registry.
     *
     * @return the registry, never {@code null}
     */
    AchievementRegistry registry();

    /**
     * Returns every progress record for one player.
     *
     * <p>Served from the RAM cache when the player is cached, and loaded asynchronously
     * from storage otherwise. The future never completes on a game thread doing I/O.
     *
     * @param playerId the player to look up
     * @return a future completing with an immutable snapshot
     */
    CompletableFuture<List<AchievementProgress>> progressOf(UUID playerId);

    /**
     * Looks up one player's progress with a single achievement.
     *
     * @param playerId      the player to look up
     * @param achievementId the achievement to look up
     * @return a future completing with the record, or empty when the player has none
     */
    CompletableFuture<Optional<AchievementProgress>> progressOf(UUID playerId, String achievementId);

    /**
     * Returns the identifiers a player has unlocked.
     *
     * @param playerId the player to look up
     * @return a future completing with an immutable set of identifiers
     */
    CompletableFuture<Set<String>> unlockedOf(UUID playerId);

    /**
     * Awards one achievement to a player, if they have not already unlocked it.
     *
     * <p>The RAM cache is updated first so the player sees the result immediately, and the
     * storage write is flushed asynchronously behind it. The returned future completes when
     * the write is durable — a caller that only wants the player to see the change does
     * not have to wait for it.
     *
     * @param playerId      the player to award
     * @param achievementId the achievement to award
     * @return a future completing with the updated record, or empty when the achievement
     *         is unknown or already unlocked
     */
    CompletableFuture<Optional<AchievementProgress>> award(UUID playerId, String achievementId);

    /**
     * Returns one achievement definition.
     *
     * @param achievementId the identifier to look up
     * @return the definition, or empty when unknown
     */
    Optional<Achievement> definition(String achievementId);

    /**
     * Returns the total score a player has earned.
     *
     * @param playerId the player to look up
     * @return a future completing with the summed score
     */
    CompletableFuture<Integer> scoreOf(UUID playerId);
}
