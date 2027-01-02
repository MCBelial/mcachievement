package io.github.mcbelial.mcachievement.bukkit.bridge;

import io.github.mcbelial.mcachievement.api.model.TriggerType;
import io.github.mcbelial.mcachievement.common.actions.ServerView;
import org.bukkit.Material;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;

import java.util.Locale;
import java.util.Optional;
import java.util.UUID;

/** {@link ServerView} over the Bukkit server. Its lookups are safe off the main thread. */
public final class BukkitServerView implements ServerView {

    private final Plugin plugin;

    /**
     * @param plugin the MCAchievement plugin
     */
    public BukkitServerView(Plugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public Optional<UUID> onlinePlayer(String name) {
        Player player = this.plugin.getServer().getPlayerExact(name);
        return player == null ? Optional.empty() : Optional.of(player.getUniqueId());
    }

    @Override
    public boolean hasPermission(UUID playerUuid, String permission) {
        Player player = this.plugin.getServer().getPlayer(playerUuid);
        return player != null && (player.isOp() || player.hasPermission(permission));
    }

    @Override
    public boolean isTarget(TriggerType type, String target) {
        if (target.isEmpty()) {
            return true;
        }
        Material material = Material.matchMaterial(target);
        return switch (type) {
            case KILL -> isEntity(target);
            case BREAK -> material != null && material.isBlock();
            case CRAFT, FISH -> material != null && material.isItem();
            case JOIN, MANUAL -> false;
        };
    }

    private static boolean isEntity(String target) {
        try {
            return EntityType.valueOf(target.toUpperCase(Locale.ROOT)).isAlive();
        } catch (IllegalArgumentException unknown) {
            return false;
        }
    }
}
