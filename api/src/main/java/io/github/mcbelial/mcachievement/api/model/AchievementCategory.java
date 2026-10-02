package io.github.mcbelial.mcachievement.api.model;

/**
 * The kind of activity an {@link Achievement} rewards.
 *
 * <p>This enum is part of the public contract. Adding a constant is a compatible change;
 * removing or renaming one is not, and existing consumers will fail to link against it.
 * Codes are persisted, so a constant's {@link #getCode()} is permanent.
 */
public enum AchievementCategory {

    /** Ordinary progression the player earns by playing. */
    PROGRESSION("progression"),
    /** Exploration of the world — biomes, structures, dimensions. */
    EXPLORATION("exploration"),
    /** Combat against hostile mobs. */
    COMBAT("combat"),
    /** Resource gathering and crafting. */
    GATHERING("gathering"),
    /** Advancements tied to a specific game mechanic. */
    SPECIAL("special");

    private final String code;

    AchievementCategory(final String code) {
        this.code = code;
    }

    /**
     * Returns the stable persisted identifier for this category.
     *
     * @return the category code, never {@code null}
     */
    public String getCode() {
        return this.code;
    }

    /**
     * Resolves a category from its persisted code.
     *
     * @param code the code to look up, may be {@code null}
     * @return the matching category, or {@code null} if the code is unknown
     */
    public static AchievementCategory fromCode(final String code) {
        if (code == null) {
            return null;
        }
        for (final AchievementCategory category : values()) {
            if (category.code.equals(code)) {
                return category;
            }
        }
        return null;
    }
}
