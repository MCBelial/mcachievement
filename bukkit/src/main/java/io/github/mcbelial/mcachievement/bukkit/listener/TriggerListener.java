package io.github.mcbelial.mcachievement.bukkit.listener;

import io.github.mcbelial.mcachievement.api.model.TriggerType;
import io.github.mcbelial.mcachievement.common.MCAchievementProvider;
import io.github.mcengine.mclibs.api.account.Account;
import io.github.mcengine.mclibs.bukkit.scheduler.PlatformScheduler;
import org.bukkit.Material;
import org.bukkit.entity.Item;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.entity.EntityDeathEvent;
import org.bukkit.event.inventory.CraftItemEvent;
import org.bukkit.event.inventory.InventoryAction;
import org.bukkit.event.player.PlayerFishEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.inventory.ItemStack;

import java.util.Arrays;
import java.util.logging.Level;
import java.util.logging.Logger;

/** Counts what players do. Nothing here waits: counting happens in memory. */
public final class TriggerListener implements Listener {

    /** A realm plugin needs a moment after a join to know where the player is. */
    private static final long JOIN_DELAY_TICKS = 40;

    private final MCAchievementProvider provider;
    private final PlatformScheduler scheduler;
    private final Logger logger;

    /**
     * @param provider  counts
     * @param scheduler looks at a player a moment later
     * @param logger    where a failed save is reported
     */
    public TriggerListener(MCAchievementProvider provider, PlatformScheduler scheduler, Logger logger) {
        this.provider = provider;
        this.scheduler = scheduler;
        this.logger = logger;
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onDeath(EntityDeathEvent event) {
        LivingEntity dead = event.getEntity();
        Player killer = dead.getKiller();
        if (killer != null && killer != dead) {
            count(killer, TriggerType.KILL, dead.getType().getKey().getKey(), 1);
        }
    }

    // shortcut: a block placed and broken again counts each time; track placed blocks if that is abused.
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onBreak(BlockBreakEvent event) {
        count(event.getPlayer(), TriggerType.BREAK, key(event.getBlock().getType()), 1);
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onCraft(CraftItemEvent event) {
        if (!(event.getWhoClicked() instanceof Player player) || event.getAction() == InventoryAction.NOTHING) {
            return;
        }
        ItemStack result = event.getRecipe().getResult();
        Material type = result.getType();
        if (!event.isShiftClick()) {
            count(player, TriggerType.CRAFT, key(type), result.getAmount());
            return;
        }
        // A shift click crafts as often as it can, so count what arrived in the inventory.
        int before = held(player, type);
        this.scheduler.runForEntityLater(player,
                () -> count(player, TriggerType.CRAFT, key(type), held(player, type) - before), 1);
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onFish(PlayerFishEvent event) {
        if (event.getState() == PlayerFishEvent.State.CAUGHT_FISH && event.getCaught() instanceof Item item) {
            count(event.getPlayer(), TriggerType.FISH, key(item.getItemStack().getType()), 1);
        }
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onJoin(PlayerJoinEvent event) {
        Player player = event.getPlayer();
        this.scheduler.runForEntityLater(player, () -> count(player, TriggerType.JOIN, "", 1), JOIN_DELAY_TICKS);
    }

    private static String key(Material material) {
        return material.getKey().getKey();
    }

    private static int held(Player player, Material type) {
        return Arrays.stream(player.getInventory().getStorageContents())
                .filter(item -> item != null && item.getType() == type)
                .mapToInt(ItemStack::getAmount).sum();
    }

    private void count(Player player, TriggerType type, String target, int amount) {
        this.provider.count(Account.player(player.getUniqueId()), type, target, amount)
                .exceptionally(failure -> {
                    this.logger.log(Level.WARNING, "Could not save achievement progress", failure);
                    return null;
                });
    }
}
