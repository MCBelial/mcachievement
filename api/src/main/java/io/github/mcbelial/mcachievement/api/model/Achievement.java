package io.github.mcbelial.mcachievement.api.model;

import java.util.List;
import java.util.Objects;

/**
 * An immutable definition of one achievement.
 *
 * @param id          the stable identifier used in storage and in commands; it never changes
 * @param category    the kind of activity this rewards
 * @param name        the display name, which may be changed
 * @param description what it is for
 * @param icon        an item id, such as {@code minecraft:diamond}
 * @param points      score awarded on unlock, never negative
 * @param hidden      whether the achievement is revealed only after it is unlocked
 * @param trigger     what counts towards it
 * @param goal        how often the trigger has to happen, 1 or more
 * @param rewards     what is run when it unlocks
 */
public record Achievement(
        String id,
        AchievementCategory category,
        String name,
        String description,
        String icon,
        int points,
        boolean hidden,
        Trigger trigger,
        int goal,
        List<Reward> rewards
) {

    /** The most characters of an id. */
    public static final int MAX_ID = 64;

    /**
     * Validates this achievement's invariants.
     *
     * @throws NullPointerException     if any reference field is {@code null}
     * @throws IllegalArgumentException if the id is not lower case letters, digits and underscores, the name is blank,
     *                                  the score is negative or the goal is below 1
     */
    public Achievement {
        Objects.requireNonNull(id, "id must not be null");
        Objects.requireNonNull(category, "category must not be null");
        Objects.requireNonNull(name, "name must not be null");
        Objects.requireNonNull(description, "description must not be null");
        Objects.requireNonNull(icon, "icon must not be null");
        Objects.requireNonNull(trigger, "trigger must not be null");
        rewards = List.copyOf(rewards);
        if (!id.matches("[a-z0-9_]{1," + MAX_ID + "}")) {
            throw new IllegalArgumentException("id must be 1 to " + MAX_ID + " lower case letters, digits and underscores");
        }
        if (name.isBlank()) {
            throw new IllegalArgumentException("name must not be blank");
        }
        if (points < 0) {
            throw new IllegalArgumentException("points must not be negative: " + points);
        }
        if (goal < 1) {
            throw new IllegalArgumentException("goal must be 1 or more: " + goal);
        }
    }
}
