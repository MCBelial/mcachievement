package io.github.mcbelial.mcachievement.papermc.scheduler;

import io.github.mcbelial.mcachievement.bukkit.scheduler.PlatformScheduler;
import io.github.mcbelial.mcachievement.bukkit.scheduler.PlatformTask;
import io.papermc.paper.threadedregions.scheduler.ScheduledTask;
import org.bukkit.Location;
import org.bukkit.entity.Entity;
import org.bukkit.plugin.Plugin;

import java.util.Objects;
import java.util.concurrent.TimeUnit;

/**
 * {@link PlatformScheduler} for PaperMC.
 *
 * <p>Paper runs every region on one main thread, so every synchronous method here ends up
 * on that thread and the three of them are interchangeable. They are still written as three
 * separate calls rather than collapsed into one, because that is the shape
 * {@link PlatformScheduler} promises and the shape a caller writes against: code that
 * anchors to an entity on Paper must keep anchoring to an entity on Folia, where it means
 * something different.
 *
 * <p>Note that this uses Paper's region-aware schedulers rather than the classic
 * {@code BukkitScheduler}. {@code BukkitScheduler.runTask} throws if it is called off the
 * main thread, and hopping back from {@link #runAsync} is exactly the pattern this plugin
 * depends on — so the classic scheduler would turn a normal async-then-sync flow into a
 * crash. Paper implements these same interfaces for precisely that reason, and they behave
 * as the main thread here.
 */
public final class PaperPlatformScheduler implements PlatformScheduler {

    private final Plugin plugin;

    /**
     * Creates a scheduler for a plugin.
     *
     * @param plugin the owning plugin, used to attribute every scheduled task
     */
    public PaperPlatformScheduler(final Plugin plugin) {
        this.plugin = Objects.requireNonNull(plugin, "plugin must not be null");
    }

    @Override
    public void runForEntity(final Entity entity, final Runnable task, final Runnable retired) {
        // On Paper the entity scheduler runs on the main thread, so `retired` is only ever
        // invoked if the entity is removed before the next tick. Forwarded rather than
        // dropped so a caller written once behaves the same on both platforms.
        this.plugin.getServer().getGlobalRegionScheduler().execute(this.plugin, () -> {
            if (entity.isValid()) {
                task.run();
            } else if (retired != null) {
                retired.run();
            }
        });
    }

    @Override
    public void runAtLocation(final Location location, final Runnable task) {
        this.plugin.getServer().getRegionScheduler().execute(this.plugin, location, task);
    }

    @Override
    public void runGlobal(final Runnable task) {
        this.plugin.getServer().getGlobalRegionScheduler().execute(this.plugin, task);
    }

    @Override
    public void runAsync(final Runnable task) {
        this.plugin.getServer().getAsyncScheduler().runNow(this.plugin, scheduled -> task.run());
    }

    @Override
    public PlatformTask runAsyncAtFixedRate(
            final Runnable task,
            final long initialDelayMillis,
            final long periodMillis) {

        final ScheduledTask handle = this.plugin.getServer().getAsyncScheduler()
                .runAtFixedRate(
                        this.plugin,
                        scheduled -> task.run(),
                        initialDelayMillis,
                        periodMillis,
                        TimeUnit.MILLISECONDS);

        return handle::cancel;
    }
}
