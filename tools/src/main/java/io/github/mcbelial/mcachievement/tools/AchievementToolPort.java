package io.github.mcbelial.mcachievement.tools;

import io.github.mcbelial.mcachievement.api.model.Account;
import io.github.mcbelial.mcachievement.api.model.Achievement;
import io.github.mcbelial.mcachievement.api.model.AchievementProgress;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

/**
 * The platform-free view of MCAchievement that the AI tools work through.
 *
 * <p>The bukkit module implements it over the live provider. No method touches a player
 * entity, so the tools are safe to run from whatever thread MCAgents calls them on.
 */
public interface AchievementToolPort {

    /**
     * @return {@code true} while MCAchievement is enabled and serving.
     */
    boolean isReady();

    /**
     * @param playerUuid the player to look for
     * @return {@code true} when the player is online on this server
     */
    boolean isOnlinePlayer(UUID playerUuid);

    /**
     * @param name an online player's name, any case
     * @return the player's UUID, or empty when nobody by that name is online
     */
    Optional<UUID> onlinePlayer(String name);

    /**
     * @param playerUuid an online player
     * @param permission the permission node
     * @return {@code true} when the player holds it
     */
    boolean hasPermission(UUID playerUuid, String permission);

    /**
     * @param playerUuid the player
     * @return the account their progress belongs to right now
     */
    CompletableFuture<Account> accountOf(UUID playerUuid);

    /**
     * @return every loaded definition, in configuration order
     */
    List<Achievement> definitions();

    /**
     * @param account the account
     * @return its progress records
     */
    CompletableFuture<List<AchievementProgress>> progressOf(Account account);

    /**
     * @param account       the account to award
     * @param achievementId the achievement
     * @return the new record, or empty when unknown or already unlocked
     */
    CompletableFuture<Optional<AchievementProgress>> award(Account account, String achievementId);
}
