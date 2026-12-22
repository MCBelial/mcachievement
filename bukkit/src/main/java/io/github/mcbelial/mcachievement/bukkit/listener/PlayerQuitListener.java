package io.github.mcbelial.mcachievement.bukkit.listener;

import io.github.mcbelial.mcachievement.common.AchievementService;
import io.github.mcengine.mclibs.api.account.Account;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerQuitEvent;

import java.util.Objects;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Flushes a leaving player's account and drops it from the RAM cache.
 *
 * <p>Nothing here blocks: the flush is a future, and the cache entry is dropped only once
 * the flush is durable, so a write in flight is never lost.
 */
public final class PlayerQuitListener implements Listener {

    private final AchievementService service;
    private final Logger logger;

    /**
     * @param service the running service
     * @param logger  where a failed flush is reported
     */
    public PlayerQuitListener(final AchievementService service, final Logger logger) {
        this.service = Objects.requireNonNull(service, "service must not be null");
        this.logger = Objects.requireNonNull(logger, "logger must not be null");
    }

    /**
     * @param event the quit
     */
    @EventHandler(priority = EventPriority.MONITOR)
    public void onQuit(final PlayerQuitEvent event) {
        final String name = event.getPlayer().getName();
        final Account account = Account.player(event.getPlayer().getUniqueId());
        this.service.flush(account)
                .thenRun(() -> this.service.forget(account))
                .exceptionally(failure -> {
                    this.logger.log(Level.WARNING, "Could not save achievement progress for " + name, failure);
                    return null;
                });
    }
}
