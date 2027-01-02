package io.github.mcbelial.mcachievement.api.model;

import java.util.Map;
import java.util.Objects;

/**
 * A call of an AI tool of the {@code reward} category, run when an achievement unlocks.
 *
 * @param tool      the tool name
 * @param arguments what it is called with; {@code {player}} in a text is replaced by the player's name
 */
public record Reward(String tool, Map<String, Object> arguments) {

    /** Copies the arguments. */
    public Reward {
        Objects.requireNonNull(tool, "tool must not be null");
        arguments = Map.copyOf(arguments);
    }
}
