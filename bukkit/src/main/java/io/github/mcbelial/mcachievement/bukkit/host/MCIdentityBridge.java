package io.github.mcbelial.mcachievement.bukkit.host;

import io.github.mcbelial.mcachievement.common.account.IdentitySource;
import org.bukkit.plugin.Plugin;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Binds {@link IdentitySource} to the live MCIdentity plugin.
 *
 * <p>Everything is resolved through MCIdentity's own classloader, the same
 * way MCEconomy binds it, so no {@code io.github.mcoriax} artifact is on
 * MCAchievement's classpath. Only the active-identity lookup is read; nothing
 * touches MCIdentity's database or config. Every failure answers empty,
 * which {@link io.github.mcbelial.mcachievement.common.account.PlayerAccounts}
 * turns into the player's own account.</p>
 */
public final class MCIdentityBridge implements IdentitySource {

    /**
     * The host plugin name, as declared in its {@code plugin.yml}.
     */
    public static final String PLUGIN_NAME = "MCIdentity";

    /**
     * The host class holding the provider singleton.
     */
    private static final String PROVIDER_CLASS = "io.github.mcoriax.mcidentity.common.MCIdentityProvider";

    /**
     * The plugin logger.
     */
    private final Logger logger;

    /**
     * The {@code MCIdentityProvider.instance} singleton field.
     */
    private final Field instanceField;

    /**
     * The static {@code hasDatabase()} readiness probe.
     */
    private final Method hasDatabase;

    /**
     * The instance method resolving a player's equipped identity.
     */
    private final Method getActiveIdentity;

    /**
     * Whether a lookup failure has been logged, so a lasting problem is
     * reported once rather than on every event.
     */
    private volatile boolean failureLogged;

    private MCIdentityBridge(Logger logger, Field instanceField, Method hasDatabase, Method getActiveIdentity) {
        this.logger = logger;
        this.instanceField = instanceField;
        this.hasDatabase = hasDatabase;
        this.getActiveIdentity = getActiveIdentity;
    }

    /**
     * Resolves the binding against the loaded MCIdentity plugin.
     *
     * @param host   The MCIdentity plugin.
     * @param logger This plugin's logger.
     * @return The bound source, or empty when MCIdentity is disabled or does
     *         not expose the expected provider.
     */
    public static Optional<MCIdentityBridge> resolve(Plugin host, Logger logger) {
        if (host == null || !host.isEnabled()) {
            logger.warning(PLUGIN_NAME + " is installed but not enabled; achievement progress belongs to players.");
            return Optional.empty();
        }
        try {
            Class<?> provider = Class.forName(PROVIDER_CLASS, false, host.getClass().getClassLoader());
            return Optional.of(new MCIdentityBridge(logger, provider.getField("instance"),
                provider.getMethod("hasDatabase"), provider.getMethod("getActiveIdentity", UUID.class)));
        } catch (ReflectiveOperationException | RuntimeException e) {
            logger.warning("Could not bind to " + PLUGIN_NAME + " (" + e.getClass().getSimpleName() + ": "
                + e.getMessage() + "); achievement progress belongs to players.");
            return Optional.empty();
        }
    }

    @Override
    public boolean isAvailable() {
        try {
            return Boolean.TRUE.equals(hasDatabase.invoke(null));
        } catch (ReflectiveOperationException | RuntimeException e) {
            logOnce(e);
            return false;
        }
    }

    @Override
    public CompletableFuture<Optional<UUID>> activeIdentity(UUID playerUuid) {
        if (playerUuid == null) {
            return CompletableFuture.completedFuture(Optional.empty());
        }
        try {
            Object provider = instanceField.get(null);
            if (provider == null
                || !(getActiveIdentity.invoke(provider, playerUuid) instanceof CompletableFuture<?> future)) {
                return CompletableFuture.completedFuture(Optional.empty());
            }
            return future.thenApply(MCIdentityBridge::asUuid).exceptionally(ex -> {
                logOnce(ex);
                return Optional.empty();
            });
        } catch (ReflectiveOperationException | RuntimeException e) {
            logOnce(e);
            return CompletableFuture.completedFuture(Optional.empty());
        }
    }

    /**
     * Narrows the host's {@code Optional<UUID>} without trusting its shape.
     *
     * @param result What the host's future completed with.
     * @return The identity UUID, or empty.
     */
    private static Optional<UUID> asUuid(Object result) {
        if (result instanceof Optional<?> optional && optional.orElse(null) instanceof UUID uuid) {
            return Optional.of(uuid);
        }
        return Optional.empty();
    }

    /**
     * Logs the first lookup failure and stays quiet afterwards.
     *
     * @param error The failure.
     */
    private void logOnce(Throwable error) {
        if (failureLogged) {
            return;
        }
        failureLogged = true;
        logger.log(Level.WARNING, "Could not read the active identity from " + PLUGIN_NAME
            + "; achievement progress falls back to players. This message is logged once.", error);
    }
}
