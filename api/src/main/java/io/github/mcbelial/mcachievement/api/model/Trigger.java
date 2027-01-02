package io.github.mcbelial.mcachievement.api.model;

import java.util.Objects;

/**
 * What counts towards an achievement.
 *
 * @param type   what happens
 * @param target the entity, block or item it happens to, such as {@code zombie}; empty for any
 */
public record Trigger(TriggerType type, String target) {

    /** Awarded by hand only. */
    public static final Trigger MANUAL = new Trigger(TriggerType.MANUAL, "");

    /** Rejects nulls. */
    public Trigger {
        Objects.requireNonNull(type, "type must not be null");
        Objects.requireNonNull(target, "target must not be null");
    }

    /**
     * @param happened what happened
     * @param to       what it happened to
     * @return whether it counts
     */
    public boolean matches(final TriggerType happened, final String to) {
        return this.type == happened && this.type != TriggerType.MANUAL
                && (this.target.isEmpty() || this.target.equals(to));
    }
}
