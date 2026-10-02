package io.github.mcbelial.mcachievement.common;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.ThreadFactory;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * The single pool every piece of blocking work in this plugin runs on.
 *
 * <p>One pool, not one per caller, for two reasons. A cache miss, a storage read, and a
 * flush all draw from the same bounded capacity, so a burst of them cannot each spawn
 * threads and exhaust the server. And because every future completes on this pool, a
 * caller that needs to touch world state hops to a scheduler rather than assuming the
 * result is on the main thread.
 *
 * <p>Threads are daemons so a forgotten shutdown can never hold the server open.
 */
public final class AsyncExecutor {

    private static volatile ExecutorService executor;

    private AsyncExecutor() {
    }

    /**
     * Returns the shared pool, starting it on first use.
     *
     * @return the pool
     */
    public static ExecutorService executor() {
        ExecutorService current = AsyncExecutor.executor;
        if (current == null || current.isShutdown()) {
            synchronized (AsyncExecutor.class) {
                if (AsyncExecutor.executor == null || AsyncExecutor.executor.isShutdown()) {
                    AsyncExecutor.executor = Executors.newFixedThreadPool(
                            Math.max(2, Runtime.getRuntime().availableProcessors()),
                            AsyncExecutor.threadFactory());
                }
                current = AsyncExecutor.executor;
            }
        }
        return current;
    }

    /**
     * Shuts the pool down and lets the next call start a fresh one.
     *
     * <p>Called once at plugin disable, off the game thread. Shutting down and replacing
     * rather than terminating permanently means a reload does not need a classloader to be
     * thrown away first.
     */
    public static void shutdown() {
        synchronized (AsyncExecutor.class) {
            final ExecutorService current = AsyncExecutor.executor;
            AsyncExecutor.executor = null;
            if (current != null) {
                current.shutdown();
            }
        }
    }

    private static ThreadFactory threadFactory() {
        final AtomicInteger counter = new AtomicInteger();
        return runnable -> {
            final Thread thread = new Thread(runnable, "MCAchievement-Async-" + counter.incrementAndGet());
            thread.setDaemon(true);
            return thread;
        };
    }
}
