package io.github.mcbelial.mcachievement.api.model;

import java.time.Instant;
import java.util.Objects;
import java.util.Optional;

/**
 * How far one account has got with one {@link Achievement}.
 *
 * <p>Immutable. A change produces a new instance rather than mutating this one, because a
 * progress record is read from the RAM cache on one region thread while a flush to
 * storage is in flight on another — an instance that changed underneath a reader would
 * make the cache's guarantees meaningless.
 *
 * @param account   the account this progress belongs to: a player, or their active
 *                  MCIdentity identity
 * @param achievementId the achievement being tracked
 * @param tier      how many tiers have been completed, never negative
 * @param unlockedAt when it was first unlocked, empty while still locked
 */
public record AchievementProgress(
        Account account,
        String achievementId,
        int tier,
        Optional<Instant> unlockedAt
) {

    /**
     * Creates a locked progress record at tier zero.
     *
     * @param account       the account this progress belongs to
     * @param achievementId the achievement being tracked
     * @return a locked record with no unlock time
     */
    public static AchievementProgress locked(final Account account, final String achievementId) {
        return new AchievementProgress(account, achievementId, 0, Optional.empty());
    }

    /**
     * Returns whether this achievement has been unlocked.
     *
     * @return {@code true} when an unlock time is present
     */
    public boolean isUnlocked() {
        return this.unlockedAt.isPresent();
    }

    /**
     * Returns a copy unlocked at the given moment, at the given tier.
     *
     * <p>An already-unlocked record keeps its original timestamp: the moment a player
     * first earned something is not overwritten every time it is awarded again.
     *
     * @param unlockedTier the tier being completed
     * @param when         the moment of unlock
     * @return the unlocked progress
     */
    public AchievementProgress unlockedAt(final int unlockedTier, final Instant when) {
        return new AchievementProgress(
                this.account,
                this.achievementId,
                unlockedTier,
                Optional.of(this.unlockedAt.orElse(Objects.requireNonNull(when, "when must not be null"))));
    }

    /**
     * Returns a copy advanced to the next tier, marking it unlocked if it was locked.
     *
     * @param when the moment of completion
     * @return the advanced progress
     */
    public AchievementProgress advanced(final Instant when) {
        return this.unlockedAt(this.tier + 1, when);
    }

    /**
     * Validates this record's invariants.
     *
     * @throws NullPointerException     if a reference field is {@code null}
     * @throws IllegalArgumentException if the tier is negative
     */
    public AchievementProgress {
        Objects.requireNonNull(account, "account must not be null");
        Objects.requireNonNull(achievementId, "achievementId must not be null");
        Objects.requireNonNull(unlockedAt, "unlockedAt must not be null, use Optional.empty()");
        if (achievementId.isBlank()) {
            throw new IllegalArgumentException("achievementId must not be blank");
        }
        if (tier < 0) {
            throw new IllegalArgumentException("tier must not be negative: " + tier);
        }
    }
}
