package io.github.mcbelial.mcachievement.bukkit;

import io.github.mcbelial.mcachievement.api.MCAchievementProvider;
import io.github.mcbelial.mcachievement.api.storage.AchievementStore;
import io.github.mcbelial.mcachievement.bukkit.scheduler.PlatformScheduler;
import io.github.mcbelial.mcachievement.bukkit.scheduler.Schedulers;
import io.github.mcbelial.mcachievement.common.AchievementService;
import io.github.mcbelial.mcachievement.common.AchievementStorage;
import io.github.mcbelial.mcachievement.common.AsyncExecutor;
import io.github.mcbelial.mcachievement.common.cache.AchievementCache;
import io.github.mcbelial.mcachievement.common.registry.CachedAchievementRegistry;
import org.bukkit.plugin.ServicePriority;
import org.bukkit.plugin.java.JavaPlugin;

import java.time.Clock;
import java.util.logging.Level;

/**
 * The plugin lifecycle every MCAchievement entry point shares.
 *
 * <p>The SpigotMC, PaperMC and Folia plugins and the universal engine differ only in the
 * {@link PlatformScheduler} they install, so that is the one thing a subclass supplies.
 * The scheduler is installed first, before anything else runs, so the rest of the plugin
 * schedules through {@link Schedulers} and never knows which one it got.
 *
 * <p>The provider is published through Bukkit's {@code ServicesManager}, which is how a
 * third-party plugin obtains it: it asks for {@link MCAchievementProvider} rather than
 * constructing anything, and so is unaffected by this class's internals.
 */
public abstract class AbstractMCAchievementPlugin extends JavaPlugin {

    private MCAchievementProvider provider;

    /**
     * Builds the scheduler for the server this plugin is running on.
     *
     * @return the scheduler to install
     */
    protected abstract PlatformScheduler createScheduler();

    @Override
    public void onEnable() {
        Schedulers.set(createScheduler());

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
     * @throws IllegalStateException if the service did not start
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
     * @return the assembled provider
     */
    private AchievementService startProvider() {
        final AchievementStore store = AchievementStorage.open(AchievementStorage.Backend.MEMORY);
        final AchievementCache cache = new AchievementCache(store);
        final CachedAchievementRegistry registry = new CachedAchievementRegistry(store::loadAll);

        return new AchievementService(registry, cache, store, Clock.systemUTC());
    }
}
