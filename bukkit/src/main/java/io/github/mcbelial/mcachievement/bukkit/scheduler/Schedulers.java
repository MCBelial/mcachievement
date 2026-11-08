package io.github.mcbelial.mcachievement.bukkit.scheduler;

import org.bukkit.Location;
import org.bukkit.entity.Entity;

import java.util.Objects;

/**
 * The static access point to the active {@link PlatformScheduler}.
 *
 * <p>The engine installs the implementation matching the running server once, in
 * {@code onEnable}, through {@link #set(PlatformScheduler)}. Shared code then schedules
 * through here and never learns which server it is on.
 *
 * <p>Installed before any listener can fire, but read afterwards from region threads on
 * Folia, so the field is {@code volatile} — without it a region thread is not guaranteed
 * to observe the write that {@code onEnable} made.
 */
public final class Schedulers {

    private static volatile PlatformScheduler scheduler;

    private Schedulers() {
        throw new UnsupportedOperationException("Schedulers is a static access point and is never constructed");
    }

    /**
     * Installs the scheduler for the running server. Called once, during plugin enable.
     *
     * @param impl the platform-specific implementation
     */
    public static void set(final PlatformScheduler impl) {
        scheduler = Objects.requireNonNull(impl, "scheduler must not be null");
    }

    /**
     * Returns the installed scheduler.
     *
     * @return the active scheduler
     * @throws IllegalStateException if called before the plugin has enabled, which means
     *                               something scheduled work during class initialisation —
     *                               a bug that would otherwise surface much later as a null
     *                               dereference on a player thread
     */
    public static PlatformScheduler get() {
        final PlatformScheduler active = scheduler;
        if (active == null) {
            throw new IllegalStateException("no PlatformScheduler installed; the plugin is not enabled yet");
        }
        return active;
    }

    /**
     * Runs a task on the thread owning an entity.
     *
     * @param entity the entity whose owning thread should run the task
     * @param task   the work to run
     */
    public static void runForEntity(final Entity entity, final Runnable task) {
        runForEntity(entity, task, null);
    }

    /**
     * Runs a task on the thread owning an entity, with a fallback for a retired entity.
     *
     * @param entity  the entity whose owning thread should run the task
     * @param task    the work to run
     * @param retired optional callback run instead if the entity is gone first; may be null
     */
    public static void runForEntity(final Entity entity, final Runnable task, final Runnable retired) {
        get().runForEntity(entity, task, retired);
    }

    /**
     * Runs a task on the thread owning a location.
     *
     * @param location the location whose owning thread should run the task
     * @param task     the work to run
     */
    public static void runAtLocation(final Location location, final Runnable task) {
        get().runAtLocation(location, task);
    }

    /**
     * Runs a task on the global region thread.
     *
     * @param task the work to run
     */
    public static void runGlobal(final Runnable task) {
        get().runGlobal(task);
    }

    /**
     * Runs a task off the game thread.
     *
     * @param task the work to run
     */
    public static void runAsync(final Runnable task) {
        get().runAsync(task);
    }

    /**
     * Schedules a repeating task off the game thread.
     *
     * @param task               the work to run on each interval
     * @param initialDelayMillis delay before the first run, in milliseconds
     * @param periodMillis       interval between runs, in milliseconds
     * @return a handle that cancels the repetition
     */
    public static PlatformTask runAsyncAtFixedRate(
            final Runnable task,
            final long initialDelayMillis,
            final long periodMillis) {

        return get().runAsyncAtFixedRate(task, initialDelayMillis, periodMillis);
    }
}
