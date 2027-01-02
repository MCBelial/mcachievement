package io.github.mcbelial.mcachievement.api.model;

import java.util.Locale;

/** What counts towards an {@link Achievement}. */
public enum TriggerType {

    /** Killing an entity of a type. */
    KILL,
    /** Breaking a block. */
    BREAK,
    /** Crafting an item. */
    CRAFT,
    /** Catching something with a fishing rod. */
    FISH,
    /** Joining the server. */
    JOIN,
    /** Nothing counts on its own: a person or a plugin awards it. */
    MANUAL;

    /** {@return the stored name} */
    public String code() {
        return name().toLowerCase(Locale.ROOT);
    }
}
