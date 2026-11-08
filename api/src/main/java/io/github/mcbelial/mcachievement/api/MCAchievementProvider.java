package io.github.mcbelial.mcachievement.api;

import io.github.mcbelial.mcachievement.api.model.Account;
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
 *
 * <p><strong>Progress belongs to an {@link Account}</strong> — an {@code account_type}
 * plus an {@code account_uuid}, the key MCEconomy uses for wallets. A player's account is
 * their active MCIdentity identity when MCIdentity is installed, and the player otherwise;
 * {@link #accountOf(UUID)} resolves it, so a caller never decides that itself.
 */
public interface MCAchievementProvider {

    /**
     * Returns the definition registry.
     *
     * @return the registry, never {@code null}
     */
    AchievementRegistry registry();

    /**
     * Resolves the account a player's progress belongs to right now.
     *
     * <p>With MCIdentity bound, the player's active identity ({@code identity} + its UUID);
     * without it, or when it cannot be read, the player ({@code player} + their UUID).
     *
     * @param playerUuid the player
     * @return a future completing with the account; it never completes exceptionally
     */
    CompletableFuture<Account> accountOf(UUID playerUuid);

    /**
     * Returns every progress record for one account.
     *
     * <p>Served from the RAM cache when the account is cached, and loaded asynchronously
     * from storage otherwise. The future never completes on a game thread doing I/O.
     *
     * @param account the account to look up
     * @return a future completing with an immutable snapshot
     */
    CompletableFuture<List<AchievementProgress>> progressOf(Account account);

    /**
     * Looks up one account's progress with a single achievement.
     *
     * @param account       the account to look up
     * @param achievementId the achievement to look up
     * @return a future completing with the record, or empty when the account has none
     */
    CompletableFuture<Optional<AchievementProgress>> progressOf(Account account, String achievementId);

    /**
     * Returns the identifiers an account has unlocked.
     *
     * @param account the account to look up
     * @return a future completing with an immutable set of identifiers
     */
    CompletableFuture<Set<String>> unlockedOf(Account account);

    /**
     * Awards one achievement to an account, if it has not already unlocked it.
     *
     * <p>The RAM cache is updated first so the player sees the result immediately, and the
     * storage write is flushed asynchronously behind it. The returned future completes when
     * the write is durable — a caller that only wants the player to see the change does
     * not have to wait for it.
     *
     * @param account       the account to award
     * @param achievementId the achievement to award
     * @return a future completing with the updated record, or empty when the achievement
     *         is unknown or already unlocked
     */
    CompletableFuture<Optional<AchievementProgress>> award(Account account, String achievementId);

    /**
     * Returns one achievement definition.
     *
     * @param achievementId the identifier to look up
     * @return the definition, or empty when unknown
     */
    Optional<Achievement> definition(String achievementId);

    /**
     * Returns the total score an account has earned.
     *
     * @param account the account to look up
     * @return a future completing with the summed score
     */
    CompletableFuture<Integer> scoreOf(Account account);
}
