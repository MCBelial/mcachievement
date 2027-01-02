package io.github.mcbelial.mcachievement.common;

import io.github.mcbelial.mcachievement.api.model.Achievement;
import io.github.mcbelial.mcachievement.api.model.AchievementCategory;
import io.github.mcbelial.mcachievement.api.model.AchievementProgress;
import io.github.mcbelial.mcachievement.api.model.TriggerType;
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
 * On a server with realms (MCRealm) progress is kept per realm, and every function
 * about an account works in the realm the player is in now. For a player whose realm
 * is not known, such as an offline one, reads are empty and changes do nothing.
 * <p>
 * Progress belongs to an {@link Account}: a type plus a UUID. A player's account
 * is {@code player} plus their UUID. Any lower-case snake_case type of up to 50
 * characters works, so a clan plugin awards its own accounts. No argument may be
 * {@code null}: a {@code null} is refused with a {@link NullPointerException}.
 */
public final class MCAchievementProvider {

    private final CachedAchievementRegistry definitions;
    private final AchievementCache cache;
    private final ScopedProgress progress;
    private final UnlockedAchievements unlocked;
    private final AchievementAwards awards;
    private final TriggerCounter counter;
    private final AchievementDefinitions editing;
    private final AchievementRevocation revocation;
    private final RewardRunner rewards;

    /**
     * MCAchievement builds the only provider. Other plugins load it from the {@code ServicesManager}.
     *
     * @param definitions the achievements in memory
     * @param cache       progress in memory, in front of the storage
     * @param progress    progress in the current scope
     * @param unlocked    what an account has unlocked
     * @param awards      awards achievements
     * @param counter     counts triggers
     * @param editing     changes definitions
     * @param revocation  takes progress back
     * @param rewards     runs rewards
     */
    public MCAchievementProvider(
            final CachedAchievementRegistry definitions,
            final AchievementCache cache,
            final ScopedProgress progress,
            final UnlockedAchievements unlocked,
            final AchievementAwards awards,
            final TriggerCounter counter,
            final AchievementDefinitions editing,
            final AchievementRevocation revocation,
            final RewardRunner rewards) {

        this.definitions = Objects.requireNonNull(definitions, "definitions must not be null");
        this.cache = Objects.requireNonNull(cache, "cache must not be null");
        this.progress = Objects.requireNonNull(progress, "progress must not be null");
        this.unlocked = Objects.requireNonNull(unlocked, "unlocked must not be null");
        this.awards = Objects.requireNonNull(awards, "awards must not be null");
        this.counter = Objects.requireNonNull(counter, "counter must not be null");
        this.editing = Objects.requireNonNull(editing, "editing must not be null");
        this.revocation = Objects.requireNonNull(revocation, "revocation must not be null");
        this.rewards = Objects.requireNonNull(rewards, "rewards must not be null");
    }

    /** @return every achievement, by id */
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
        return this.progress.of(account);
    }

    /**
     * Gets the records of an account in every scope, such as every realm, also of a player who is offline.
     *
     * @param account the account
     * @return a future with an immutable list; the account stays in memory until {@link #unload}
     */
    public CompletableFuture<List<AchievementProgress>> everyProgressOf(final Account account) {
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

        return this.progress.of(account, achievementId);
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

    /**
     * Counts something a player did towards every achievement with that trigger. An unlock
     * is saved at once, other counts with the next {@link #flush()}.
     *
     * @param account the account
     * @param type    what happened
     * @param target  what it happened to, such as {@code zombie}; empty for a join
     * @param amount  how often, 1 or more
     * @return a future completing once it is counted
     */
    public CompletableFuture<Void> count(
            final Account account,
            final TriggerType type,
            final String target,
            final int amount) {

        return this.counter.count(account, type, target, amount);
    }

    /** @return a future completing once the storage has every count */
    public CompletableFuture<Void> flush() {
        return this.cache.flushAll();
    }

    /**
     * Creates an achievement, or replaces the one with the same id. It is live at once. The
     * reward permissions are not checked here: a plugin is trusted.
     *
     * @param achievement the definition
     * @return a future completing once it is saved
     */
    public CompletableFuture<Void> save(final Achievement achievement) {
        return this.editing.save(achievement);
    }

    /**
     * Deletes an achievement and every account's progress with it.
     *
     * @param achievementId the id
     * @return a future with whether there was such an achievement
     */
    public CompletableFuture<Boolean> delete(final String achievementId) {
        return this.editing.delete(achievementId);
    }

    /** @return a future completing once the definitions other servers changed are live here */
    public CompletableFuture<Void> reload() {
        return this.editing.reload();
    }

    /**
     * Takes an unlock and its count back.
     *
     * @param account       the account
     * @param achievementId the achievement
     * @return a future with whether there was progress to take back
     */
    public CompletableFuture<Boolean> revoke(final Account account, final String achievementId) {
        return this.revocation.revoke(account, achievementId);
    }

    /**
     * Runs the rewards of an achievement again, whether or not the account unlocked it.
     *
     * @param account     the account
     * @param achievement the achievement
     * @return a future with one line per reward saying how it went
     */
    public CompletableFuture<List<String>> reward(final Account account, final Achievement achievement) {
        return this.rewards.run(account, achievement);
    }
}
