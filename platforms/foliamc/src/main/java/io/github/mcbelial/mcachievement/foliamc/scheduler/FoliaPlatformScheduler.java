package io.github.mcbelial.mcachievement.foliamc.scheduler;

import io.github.mcbelial.mcachievement.bukkit.scheduler.PlatformScheduler;
import io.github.mcbelial.mcachievement.bukkit.scheduler.PlatformTask;
import io.papermc.paper.threadedregions.scheduler.ScheduledTask;
import org.bukkit.Location;
import org.bukkit.entity.Entity;
import org.bukkit.plugin.Plugin;

import java.util.Objects;
import java.util.concurrent.TimeUnit;

/**
 * {@link PlatformScheduler} for Folia, where the world is partitioned into independently
 * ticking regions.
 *
 * <p>Each method here maps onto a different scheduler, and the mapping is the whole point
 * of this class:
 *
 * <ul>
 *   <li>{@link #runForEntity} — the entity's own region thread, which follows the entity
 *       across region transfers. Anything touching a player: inventory, display name, tab
 *       list, per-player progress.</li>
 *   <li>{@link #runAtLocation} — the region owning that coordinate. World state that is not
 *       attached to an entity: blocks, chunks, weather, spawn positions.</li>
 *   <li>{@link #runGlobal} — the global region thread, for state belonging to no single
 *       region. Used sparingly; anchoring to an entity or a location is almost always
 *       better.</li>
 *   <li>{@link #runAsync} and {@link #runAsyncAtFixedRate} — Folia's async pool, which is
 *       already region-independent and needs no anchor. Storage work lives here and must hop
 *       back to one of the three above for any final step that touches world state.</li>
 * </ul>
 *
 * <p>Running a task on the wrong one of these is not a slowdown. Folia does not detect the
 * mistake, so it corrupts state or throws under concurrency — which is why shared code goes
 * through {@link PlatformScheduler} and never reaches a scheduler directly.
 */
public final class FoliaPlatformScheduler implements PlatformScheduler {

    private final Plugin plugin;

    /**
     * Creates a scheduler for a plugin.
     *
     * @param plugin the owning plugin, used to attribute every scheduled task
     */
    public FoliaPlatformScheduler(final Plugin plugin) {
        this.plugin = Objects.requireNonNull(plugin, "plugin must not be null");
    }

    @Override
    public void runForEntity(final Entity entity, final Runnable task, final Runnable retired) {
        // The entity scheduler is the only one of the three that can retire: an entity
        // removed between scheduling and execution — a player who logged out — drops the
        // task and runs `retired` instead. That is the behaviour a caller needs and it has
        // no equivalent on the other schedulers.
        entity.getScheduler().run(this.plugin, scheduled -> task.run(), retired);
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
