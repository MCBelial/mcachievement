package io.github.mcbelial.mcachievement.api.model;

import io.github.mcengine.mclibs.api.account.Account;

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
 * @param account   the account this progress belongs to, such as a player
 * @param achievementId the achievement being tracked
 * @param scope     the part of the server it belongs to, such as a realm id; empty when the server has none
 * @param count     how often the trigger has happened, never negative
 * @param unlockedAt when it was first unlocked, empty while still locked
 */
public record AchievementProgress(
        Account account,
        String achievementId,
        String scope,
        int count,
        Optional<Instant> unlockedAt
) {

    /**
     * Creates a locked record with nothing counted.
     *
     * @param account       the account this progress belongs to
     * @param achievementId the achievement being tracked
     * @param scope         the scope, empty when there are none
     * @return a locked record with no unlock time
     */
    public static AchievementProgress locked(final Account account, final String achievementId, final String scope) {
        return new AchievementProgress(account, achievementId, scope, 0, Optional.empty());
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
     * @param newCount the new count
     * @return a copy with that count
     */
    public AchievementProgress counted(final int newCount) {
        return new AchievementProgress(this.account, this.achievementId, this.scope, newCount, this.unlockedAt);
    }

    /**
     * Returns a copy unlocked at the given moment. An already-unlocked record keeps its
     * original timestamp.
     *
     * @param goal the count the achievement asks for
     * @param when the moment of unlock
     * @return the unlocked progress
     */
    public AchievementProgress unlockedAt(final int goal, final Instant when) {
        return new AchievementProgress(
                this.account,
                this.achievementId,
                this.scope,
                Math.max(this.count, goal),
                Optional.of(this.unlockedAt.orElse(Objects.requireNonNull(when, "when must not be null"))));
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
        Objects.requireNonNull(scope, "scope must not be null");
        Objects.requireNonNull(unlockedAt, "unlockedAt must not be null, use Optional.empty()");
        if (achievementId.isBlank()) {
            throw new IllegalArgumentException("achievementId must not be blank");
        }
        if (count < 0) {
            throw new IllegalArgumentException("count must not be negative: " + count);
        }
    }
}
