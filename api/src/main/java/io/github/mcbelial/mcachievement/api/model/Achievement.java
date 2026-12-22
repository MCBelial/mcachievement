package io.github.mcbelial.mcachievement.api.model;

import java.util.Objects;

/**
 * An immutable definition of one achievement.
 *
 * <p>A definition is data, not behaviour: it is loaded from storage or from configuration
 * and never changes while it is in use. The translation keys are the {@code
 * Component.translatable()} keys a platform module renders; the API carries no text of
 * its own, so a server running any locale is served the right string.
 *
 * @param id              the stable identifier used in storage and in commands
 * @param category        the kind of activity this rewards
 * @param nameKey         translation key for the display name
 * @param descriptionKey  translation key for the display description
 * @param iconKey         translation key for the icon material
 * @param points          score awarded on unlock, never negative
 * @param hidden          whether the achievement is revealed only after it is unlocked
 */
public record Achievement(
        String id,
        AchievementCategory category,
        String nameKey,
        String descriptionKey,
        String iconKey,
        int points,
        boolean hidden
) {

    /**
     * Validates this achievement's invariants.
     *
     * @throws NullPointerException     if any reference field is {@code null}
     * @throws IllegalArgumentException if the id is blank or the score is negative
     */
    public Achievement {
        Objects.requireNonNull(id, "id must not be null");
        Objects.requireNonNull(category, "category must not be null");
        Objects.requireNonNull(nameKey, "nameKey must not be null");
        Objects.requireNonNull(descriptionKey, "descriptionKey must not be null");
        Objects.requireNonNull(iconKey, "iconKey must not be null");
        if (id.isBlank()) {
            throw new IllegalArgumentException("id must not be blank");
        }
        if (points < 0) {
            throw new IllegalArgumentException("points must not be negative: " + points);
        }
    }
}
