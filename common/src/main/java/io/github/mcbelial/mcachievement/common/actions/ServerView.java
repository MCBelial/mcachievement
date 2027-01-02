package io.github.mcbelial.mcachievement.common.actions;

import io.github.mcbelial.mcachievement.api.model.TriggerType;

import java.util.Optional;
import java.util.UUID;

/** What the actions ask the server. */
public interface ServerView {

    /** {@return the online player of that name} */
    Optional<UUID> onlinePlayer(String name);

    /** {@return whether the player is online and holds the node or is an operator} */
    boolean hasPermission(UUID playerUuid, String permission);

    /** {@return whether the target names something the trigger can happen to; empty is always fine} */
    boolean isTarget(TriggerType type, String target);
}
