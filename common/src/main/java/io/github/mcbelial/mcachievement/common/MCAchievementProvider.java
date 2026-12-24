package io.github.mcbelial.mcachievement.common;

import io.github.mcbelial.mcachievement.api.model.Achievement;
import io.github.mcbelial.mcachievement.api.model.AchievementCategory;
import io.github.mcbelial.mcachievement.api.model.AchievementProgress;
import io.github.mcbelial.mcachievement.common.cache.AchievementCache;
import io.github.mcbelial.mcachievement.common.registry.CachedAchievementRegistry;
import io.github.mcengine.mclibs.api.account.Account;

import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

/**
 * The whole API of MCAchievement, for other plugins and for MCAchievement's own
 * listener and AI tools. The plugin registers it with Bukkit's
 * {@code ServicesManager} under this class when it enables and unregisters it
 * when it disables.
 * <p>
 * This file only declares and documents the API: each function calls the class
 * that does the work.
 * <p>
 * Every function may be called on any thread, a game thread included, and none
 * blocks. A function that returns a plain value reads memory. A future for an
 * account that is in memory is usually already complete; otherwise it completes
 * on the storage thread, so go back through a scheduler before you touch a
 * player or a world. Never {@code join()} on a game thread. A future fails when
 * the storage cannot be read or written.
 * <p>
 * Progress belongs to an {@link Account}: a type plus a UUID. A player's account
 * is {@code player} plus their UUID. Any lower-case snake_case type of up to 50
 * characters works, so a clan plugin awards its own accounts. No argument may be
 * {@code null}: a {@code null} is refused with a {@link NullPointerException}.
 */
public final class MCAchievementProvider {

    private final CachedAchievementRegistry definitions;
    private final AchievementCache cache;
    private final UnlockedAchievements unlocked;
    private final AchievementAwards awards;

    /**
     * MCAchievement builds the only provider. Other plugins load it from the {@code ServicesManager}.
     *
     * @param definitions the achievements of {@code config.yml}
     * @param cache       progress in memory, in front of the storage
     * @param unlocked    what an account has unlocked
     * @param awards      awards achievements
     */
    public MCAchievementProvider(
            final CachedAchievementRegistry definitions,
            final AchievementCache cache,
            final UnlockedAchievements unlocked,
            final AchievementAwards awards) {

        this.definitions = Objects.requireNonNull(definitions, "definitions must not be null");
        this.cache = Objects.requireNonNull(cache, "cache must not be null");
        this.unlocked = Objects.requireNonNull(unlocked, "unlocked must not be null");
        this.awards = Objects.requireNonNull(awards, "awards must not be null");
    }

    /** @return every achievement, in configuration order */
    public List<Achievement> definitions() {
        return this.definitions.all();
    }

    /**
     * @param achievementId the id to look up
     * @return the achievement, or empty when unknown
     */
    public Optional<Achievement> definition(final String achievementId) {
        return this.definitions.find(achievementId);
    }

    /**
     * @param category the category to filter by
     * @return the achievements of the category, empty when there are none
     */
    public List<Achievement> definitionsIn(final AchievementCategory category) {
        return this.definitions.byCategory(category);
    }

    /**
     * Gets the account a player's progress belongs to.
     *
     * @param playerUuid the player
     * @return a completed future with the player account
     */
    public CompletableFuture<Account> accountOf(final UUID playerUuid) {
        return CompletableFuture.completedFuture(Account.player(playerUuid));
    }

    /**
     * Gets every progress record of an account, reading the storage when the account is not in memory.
     *
     * @param account the account
     * @return a future with an immutable list
     */
    public CompletableFuture<List<AchievementProgress>> progressOf(final Account account) {
        return this.cache.get(account);
    }

    /**
     * @param account       the account
     * @param achievementId the achievement
     * @return a future with the record, or empty when the account has none
     */
    public CompletableFuture<Optional<AchievementProgress>> progressOf(
            final Account account,
            final String achievementId) {

        return this.cache.get(account, achievementId);
    }

    /**
     * @param account the account
     * @return a future with the ids of the achievements the account unlocked
     */
    public CompletableFuture<Set<String>> unlockedOf(final Account account) {
        return this.unlocked.idsOf(account);
    }

    /**
     * @param account the account
     * @return a future with the sum of the points of the unlocked achievements that are still defined
     */
    public CompletableFuture<Integer> scoreOf(final Account account) {
        return this.unlocked.scoreOf(account);
    }

    /**
     * Unlocks one achievement for an account. Memory is updated first, so the next read
     * shows it; the future completes when the storage has it. When the write fails the
     * future fails, and the unlock stays in memory: call this again, or {@link #unload(Account)}, to write it again.
     *
     * @param account       the account
     * @param achievementId the achievement
     * @return a future with the new record, or empty when the achievement is unknown or already unlocked
     */
    public CompletableFuture<Optional<AchievementProgress>> award(
            final Account account,
            final String achievementId) {

        return this.awards.award(account, achievementId);
    }

    /**
     * Writes the progress of an account the storage does not have yet and then drops the
     * account from memory, as MCAchievement does when a player quits. A plugin that awards
     * accounts of its own calls it when one goes away.
     *
     * @param account the account
     * @return a future that completes once the storage has the progress. When it fails,
     *         the account stays in memory
     */
    public CompletableFuture<Void> unload(final Account account) {
        return this.cache.unload(account);
    }
}
