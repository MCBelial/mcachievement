package io.github.mcbelial.mcachievement.bukkit.bridge;

import io.github.mcbelial.mcachievement.api.model.Account;
import io.github.mcbelial.mcachievement.api.model.Achievement;
import io.github.mcbelial.mcachievement.api.model.AchievementProgress;
import io.github.mcbelial.mcachievement.common.AchievementService;
import io.github.mcbelial.mcachievement.tools.AchievementToolPort;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

/**
 * {@link AchievementToolPort} over the running service and the Bukkit server.
 *
 * <p>Only player lookups and permission checks touch Bukkit, and both are safe off the
 * main thread; everything else is the service's own futures.
 */
public final class BukkitAchievementToolPort implements AchievementToolPort {

    private final Plugin plugin;
    private final AchievementService service;

    /**
     * @param plugin  the MCAchievement plugin, to know whether it is still enabled
     * @param service the running service
     */
    public BukkitAchievementToolPort(Plugin plugin, AchievementService service) {
        this.plugin = plugin;
        this.service = service;
    }

    @Override
    public boolean isReady() {
        return this.plugin.isEnabled();
    }

    @Override
    public boolean isOnlinePlayer(UUID playerUuid) {
        Player player = this.plugin.getServer().getPlayer(playerUuid);
        return player != null && player.isOnline();
    }

    @Override
    public Optional<UUID> onlinePlayer(String name) {
        Player player = this.plugin.getServer().getPlayerExact(name);
        return player == null ? Optional.empty() : Optional.of(player.getUniqueId());
    }

    @Override
    public boolean hasPermission(UUID playerUuid, String permission) {
        Player player = this.plugin.getServer().getPlayer(playerUuid);
        return player != null && player.hasPermission(permission);
    }

    @Override
    public CompletableFuture<Account> accountOf(UUID playerUuid) {
        return this.service.accountOf(playerUuid);
    }

    @Override
    public List<Achievement> definitions() {
        return this.service.registry().all();
    }

    @Override
    public CompletableFuture<List<AchievementProgress>> progressOf(Account account) {
        return this.service.progressOf(account);
    }

    @Override
    public CompletableFuture<Optional<AchievementProgress>> award(Account account, String achievementId) {
        return this.service.award(account, achievementId);
    }
}
