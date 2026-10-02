package io.github.mcbelial.mcachievement.common.storage;

/**
 * Wraps a checked storage failure so it can travel through a {@link java.util.concurrent.CompletableFuture}.
 *
 * <p>A storage failure must never take the server down, and it must never be swallowed
 * silently either — a player whose progress failed to save has to be told, and the server
 * has to log it. This is the type that carries both.
 */
public class StorageException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    /**
     * Creates an exception for a failed storage operation.
     *
     * @param message   what was being attempted
     * @param throwable the underlying failure
     */
    public StorageException(final String message, final Throwable throwable) {
        super(message, throwable);
    }
}
