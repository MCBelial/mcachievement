package io.github.mcbelial.mcachievement.bukkit.scheduler;

/**
 * A handle to work that has been scheduled and can still be cancelled.
 *
 * <p>Abstracts over the platform-specific handle — a {@code BukkitTask} on a single-threaded
 * server, a {@code ScheduledTask} on a regionised one — so shared code can stop a repeating
 * task without naming a scheduler type belonging to one platform.
 */
@FunctionalInterface
public interface PlatformTask {

    /**
     * Cancels this task.
     *
     * <p>Safe to call more than once, and safe to call from any thread. A task that has
     * already run to completion, or that was never scheduled, is not an error — cancelling
     * is a request to stop, not a promise that it is still pending.
     */
    void cancel();
}
