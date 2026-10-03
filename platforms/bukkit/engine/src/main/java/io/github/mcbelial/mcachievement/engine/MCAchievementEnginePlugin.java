package io.github.mcbelial.mcachievement.engine;

import io.github.mcbelial.mcachievement.api.MCAchievementProvider;
import io.github.mcbelial.mcachievement.api.storage.AchievementStore;
import io.github.mcbelial.mcachievement.common.AchievementService;
import io.github.mcbelial.mcachievement.common.AchievementStorage;
import io.github.mcbelial.mcachievement.common.AsyncExecutor;
import io.github.mcbelial.mcachievement.common.cache.AchievementCache;
import io.github.mcbelial.mcachievement.common.registry.CachedAchievementRegistry;
import io.github.mcbelial.mcachievement.core.scheduler.PlatformScheduler;
import io.github.mcbelial.mcachievement.core.scheduler.Schedulers;
import io.github.mcbelial.mcachievement.foliamc.scheduler.FoliaPlatformScheduler;
import io.github.mcbelial.mcachievement.papermc.scheduler.PaperPlatformScheduler;
import org.bukkit.plugin.Plugin;
import org.bukkit.plugin.ServicePriority;
import org.bukkit.plugin.java.JavaPlugin;

import java.time.Clock;
import java.util.logging.Level;

/**
 * The single entry point of the universal jar, and the {@code main:} in {@code plugin.yml}.
 *
 * <p>One jar serves both PaperMC and Folia. The server is identified at enable time and the
 * matching {@link PlatformScheduler} is installed before anything else runs, so the rest of
 * the plugin schedules through {@link Schedulers} and never knows which one it got. The two
 * implementations are bundled into this jar rather than shipped separately precisely so that
 * this choice can be made at runtime — a second download would make the choice at install
 * time instead, and the whole point of Folia support is that a server owner does not have
 * to know which they run.
 *
 * <p>The provider is published through Bukkit's {@code ServicesManager}, which is how a
 * third-party plugin obtains it: it asks for {@link MCAchievementProvider} rather than
 * constructing anything, and so is unaffected by this class's internals.
 */
public class MCAchievementEnginePlugin extends JavaPlugin {

    /**
     * The server platforms this jar runs on.
     */
    public enum ServerPlatform {

        /**
         * Folia: regionised, with independently ticking regions.
         */
        FOLIA,

        /**
         * PaperMC and its downstream forks: one main thread.
         */
        PAPER;

        /**
         * Builds the scheduler for this platform.
         *
         * @param plugin the plugin the scheduler schedules work for
         * @return the platform's {@link PlatformScheduler}
         */
        PlatformScheduler createScheduler(final Plugin plugin) {
            return switch (this) {
                case FOLIA -> new FoliaPlatformScheduler(plugin);
                case PAPER -> new PaperPlatformScheduler(plugin);
            };
        }
    }

    private MCAchievementProvider provider;

    @Override
    public void onEnable() {
        // First, before anything else: every listener and command registered below may be
        // invoked on a game thread, and they schedule through Schedulers.
        final ServerPlatform platform = detectPlatform();
        Schedulers.set(platform.createScheduler(this));
        getLogger().info(() -> "Running on " + platform + "; installed the "
                + platform.name().toLowerCase() + " scheduler.");

        try {
            this.provider = startProvider();
        } catch (final RuntimeException failure) {
            getLogger().log(Level.SEVERE, "Could not start the achievement service; disabling.", failure);
            getServer().getPluginManager().disablePlugin(this);
            return;
        }

        getServer().getServicesManager()
                .register(MCAchievementProvider.class, this.provider, this, ServicePriority.Normal);
        getLogger().info("MCAchievement is enabled. Third-party plugins can request "
                + MCAchievementProvider.class.getName() + " from the services manager.");
    }

    @Override
    public void onDisable() {
        // Unregister first: a provider handed out after this point would outlive the
        // executor pool its futures complete on.
        if (this.provider != null) {
            getServer().getServicesManager().unregister(MCAchievementProvider.class, this.provider);
            this.provider = null;
        }

        // The shared pool is process-wide, so this shuts down every pending flush. Awaiting
        // them is deliberately not attempted: onDisable is called on a game thread and
        // blocking it is the one thing this plugin must never do.
        AsyncExecutor.shutdown();
        getLogger().info("MCAchievement is disabled.");
    }

    /**
     * Returns the running service, for a caller that already has a reference to this
     * plugin. Third-party plugins should ask the {@code ServicesManager} instead.
     *
     * @return the provider
     * @throws IllegalStateException if the service did not start, so a caller fails
     *                               immediately rather than working with a null provider
     */
    public MCAchievementProvider provider() {
        if (this.provider == null) {
            throw new IllegalStateException("MCAchievement is not enabled; there is no provider");
        }
        return this.provider;
    }

    /**
     * Assembles the service: a store, the cache in front of it, the definitions loaded
     * once into the registry, and the provider that ties them together.
     *
     * <p>Order matters only in that the same store instance is shared — the cache is only
     * useful if it loads through the store the flushes go to.
     *
     * @return the assembled provider
     */
    private AchievementService startProvider() {
        final AchievementStore store = AchievementStorage.open(AchievementStorage.Backend.MEMORY);
        final AchievementCache cache = new AchievementCache(store);
        final CachedAchievementRegistry registry = new CachedAchievementRegistry(store::loadAll);

        return new AchievementService(registry, cache, store, Clock.systemUTC());
    }

    /**
     * Identifies the running server.
     *
     * <p>By class presence rather than by version string or brand, because both of those can
     * be configured to lie and neither is guaranteed to exist. {@code RegionizedServer} is
     * Folia's own server class and is absent on Paper; Paper and Folia agree on everything
     * else this plugin can observe at compile time, so absence is the signal.
     *
     * @return the detected platform, defaulting to Paper when neither marker is present
     */
    private ServerPlatform detectPlatform() {
        if (classExists("io.papermc.paper.threadedregions.RegionizedServer")) {
            return ServerPlatform.FOLIA;
        }
        return ServerPlatform.PAPER;
    }

    /**
     * Reports whether a class is present at runtime.
     *
     * <p>Catches {@link LinkageError} as well as {@link ClassNotFoundException}: loading a
     * class that exists but whose own dependencies do not fails with
     * {@code NoClassDefFoundError}, and letting that escape would abort plugin enable on a
     * server that is otherwise fine. The answer to "is this class usable" is no in both
     * cases.
     *
     * @param className the fully qualified name to probe
     * @return whether the class could be loaded
     */
    private boolean classExists(final String className) {
        try {
            Class.forName(className);
            return true;
        } catch (final ClassNotFoundException | LinkageError absent) {
            return false;
        }
    }
}
