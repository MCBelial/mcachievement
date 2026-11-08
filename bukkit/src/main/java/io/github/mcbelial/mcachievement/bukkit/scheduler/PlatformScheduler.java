package io.github.mcbelial.mcachievement.bukkit.scheduler;

import org.bukkit.Location;
import org.bukkit.entity.Entity;

/**
 * Platform-agnostic scheduling, so that shared plugin logic never names a scheduler.
 *
 * <p>Paper and Folia do not agree about what thread owns what. A Paper server has one main
 * thread that owns everything; a Folia server partitions the world into regions that tick
 * independently, so a task must run on whichever scheduler owns the data it touches — and
 * running it on the wrong one is a concurrency bug, not a slow path. The two cannot be
 * reconciled at compile time, so each platform module supplies an implementation and the
 * engine installs the right one when the server enables:
 *
 * <ul>
 *   <li>{@code platforms:bukkit:papermc} — {@code PaperPlatformScheduler}.</li>
 *   <li>{@code platforms:bukkit:foliamc} — {@code FoliaPlatformScheduler}.</li>
 * </ul>
 *
 * <p>Code in this module and in {@code platforms:bukkit:core} schedules exclusively through
 * this interface. Calling a Bukkit or Folia scheduler directly from shared code is the
 * defect this type exists to prevent, because it compiles on one platform and is wrong on
 * the other.
 *
 * <p><strong>Delays are in milliseconds</strong> throughout. Ticks are a server concept and
 * a 50 ms tick is an implementation detail of the platform; the caller asks for time, not
 * for ticks.
 *
 * @see Schedulers
 */
public interface PlatformScheduler {

    /**
     * Runs a task on the thread that owns an entity.
     *
     * <p>This is the correct hop for anything touching player state: inventories, display
     * names, per-player progress, the tab list, the action bar. On Folia it is the
     * entity's own region thread, which follows the entity across region transfers; on
     * Paper it is the main thread.
     *
     * @param entity  the entity whose owning thread should run the task
     * @param task    the work to run
     * @param retired optional callback run instead when the entity is gone before the task
     *                could run — a player who logged out between scheduling and execution.
     *                May be {@code null}, in which case the task is simply dropped
     */
    void runForEntity(Entity entity, Runnable task, Runnable retired);

    /**
     * Runs a task on the thread that owns a location.
     *
     * <p>This is the correct hop for world state that is not attached to an entity: blocks,
     * chunks, weather, spawn positions. Anchoring to a location rather than an entity is
     * what makes the call safe on Folia, where the region owning that coordinate is not
     * necessarily the region owning the player who asked.
     *
     * @param location the location whose owning thread should run the task
     * @param task     the work to run
     */
    void runAtLocation(Location location, Runnable task);

    /**
     * Runs a task on the global region thread, which owns state that belongs to no single
     * region.
     *
     * <p>Used sparingly, for genuinely world-wide work: server-wide timers, iterating every
     * online player, anything that is not anchored to a location or an entity. A task that
     * <em>could</em> be anchored to an entity or a location should be — reaching for this
     * first is how Folia plugins accidentally serialise the whole server onto one thread.
     *
     * @param task the work to run
     */
    void runGlobal(Runnable task);

    /**
     * Runs a task off the game thread.
     *
     * <p>Storage reads and writes belong here and nowhere else. The task must not touch
     * world state, an entity, or an inventory: nothing is synchronising it against the
     * threads that own those, so a hop back through {@link #runForEntity},
     * {@link #runAtLocation}, or {@link #runGlobal} is required for any final step that
     * does.
     *
     * @param task the work to run
     */
    void runAsync(Runnable task);

    /**
     * Schedules a repeating task off the game thread.
     *
     * <p>The task runs on the async pool, so it is subject to the same rule as
     * {@link #runAsync} — it must hop back to a game thread for anything that touches world
     * state, once per iteration.
     *
     * @param task               the work to run on each interval
     * @param initialDelayMillis delay before the first run, in milliseconds
     * @param periodMillis       interval between runs, in milliseconds
     * @return a handle that cancels the repetition
     */
    PlatformTask runAsyncAtFixedRate(Runnable task, long initialDelayMillis, long periodMillis);
}
