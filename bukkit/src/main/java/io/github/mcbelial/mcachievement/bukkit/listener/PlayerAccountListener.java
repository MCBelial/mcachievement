package io.github.mcbelial.mcachievement.bukkit.listener;

import io.github.mcbelial.mcachievement.common.MCAchievementProvider;
import io.github.mcengine.mclibs.api.account.Account;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;

import java.util.Objects;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Saves a player's account and drops it from the RAM cache when they join and when they leave.
 *
 * <p>On a join, because another server may have changed what this one read earlier.
 *
 * <p>Nothing here blocks: the flush is a future, and the cache entry is dropped only once
 * the flush is durable, so a write in flight is never lost.
 */
public final class PlayerAccountListener implements Listener {

    private final MCAchievementProvider provider;
    private final Logger logger;

    /**
     * @param provider the achievement provider
     * @param logger  where a failed flush is reported
     */
    public PlayerAccountListener(final MCAchievementProvider provider, final Logger logger) {
        this.provider = Objects.requireNonNull(provider, "provider must not be null");
        this.logger = Objects.requireNonNull(logger, "logger must not be null");
    }

    /**
     * @param event the join
     */
    @EventHandler(priority = EventPriority.LOWEST)
    public void onJoin(final PlayerJoinEvent event) {
        unload(event.getPlayer());
    }

    /**
     * @param event the quit
     */
    @EventHandler(priority = EventPriority.MONITOR)
    public void onQuit(final PlayerQuitEvent event) {
        unload(event.getPlayer());
    }

    private void unload(final Player player) {
        final String name = player.getName();
        this.provider.unload(Account.player(player.getUniqueId()))
                .exceptionally(failure -> {
                    this.logger.log(Level.WARNING, "Could not save achievement progress for " + name, failure);
                    return null;
                });
    }
}
