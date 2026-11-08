package io.github.mcbelial.mcachievement.bukkit.scheduler;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.entity.Entity;
import org.bukkit.plugin.Plugin;
import org.bukkit.scheduler.BukkitTask;

import java.util.Objects;

/**
 * The scheduler for SpigotMC, which has one main thread and only the classic
 * {@code BukkitScheduler}.
 *
 * <p>Entity, location and global work all run on the main thread, which owns every one
 * of them on Spigot. {@code BukkitScheduler.runTask} may be called from any thread, so a
 * future that completes on the async pool can hop back here safely.
 */
public final class BukkitPlatformScheduler implements PlatformScheduler {

    /** Milliseconds per server tick at the nominal 20 ticks per second. */
    private static final long MILLIS_PER_TICK = 50L;

    private final Plugin plugin;

    /**
     * Creates a scheduler for a plugin.
     *
     * @param plugin the owning plugin, used to attribute every scheduled task
     */
    public BukkitPlatformScheduler(final Plugin plugin) {
        this.plugin = Objects.requireNonNull(plugin, "plugin must not be null");
    }

    @Override
    public void runForEntity(final Entity entity, final Runnable task, final Runnable retired) {
        Bukkit.getScheduler().runTask(this.plugin, () -> {
            if (entity.isValid()) {
                task.run();
            } else if (retired != null) {
                retired.run();
            }
        });
    }

    @Override
    public void runAtLocation(final Location location, final Runnable task) {
        Bukkit.getScheduler().runTask(this.plugin, task);
    }

    @Override
    public void runGlobal(final Runnable task) {
        Bukkit.getScheduler().runTask(this.plugin, task);
    }

    @Override
    public void runAsync(final Runnable task) {
        Bukkit.getScheduler().runTaskAsynchronously(this.plugin, task);
    }

    @Override
    public PlatformTask runAsyncAtFixedRate(
            final Runnable task,
            final long initialDelayMillis,
            final long periodMillis) {

        final BukkitTask handle = Bukkit.getScheduler().runTaskTimerAsynchronously(
                this.plugin, task, toTicks(initialDelayMillis), Math.max(1L, toTicks(periodMillis)));
        return handle::cancel;
    }

    private static long toTicks(final long millis) {
        return Math.max(0L, millis / MILLIS_PER_TICK);
    }
}
