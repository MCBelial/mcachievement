package io.github.mcbelial.mcachievement.bukkit;

import io.github.mcbelial.mcachievement.api.MCAchievementProvider;
import io.github.mcbelial.mcachievement.api.model.Achievement;
import io.github.mcbelial.mcachievement.api.storage.AchievementStore;
import io.github.mcbelial.mcachievement.bukkit.bridge.BukkitAchievementToolPort;
import io.github.mcbelial.mcachievement.bukkit.bridge.MCAgentsToolRegistrar;
import io.github.mcbelial.mcachievement.bukkit.config.AchievementsConfig;
import io.github.mcbelial.mcachievement.bukkit.config.StorageConfig;
import io.github.mcbelial.mcachievement.bukkit.host.AccountBinding;
import io.github.mcbelial.mcachievement.bukkit.listener.PlayerQuitListener;
import io.github.mcbelial.mcachievement.bukkit.scheduler.PlatformScheduler;
import io.github.mcbelial.mcachievement.bukkit.scheduler.Schedulers;
import io.github.mcbelial.mcachievement.common.AchievementService;
import io.github.mcbelial.mcachievement.common.AsyncExecutor;
import io.github.mcbelial.mcachievement.common.account.PlayerAccounts;
import io.github.mcbelial.mcachievement.common.cache.AchievementCache;
import io.github.mcbelial.mcachievement.common.registry.CachedAchievementRegistry;
import org.bukkit.plugin.ServicePriority;
import org.bukkit.plugin.java.JavaPlugin;

import java.time.Clock;
import java.util.List;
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

    private AchievementService provider;
    private AchievementStore store;

    /**
     * Builds the scheduler for the server this plugin is running on.
     *
     * @return the scheduler to install
     */
    protected abstract PlatformScheduler createScheduler();

    @Override
    public void onEnable() {
        Schedulers.set(createScheduler());
        saveDefaultConfig();

        // A fresh install ships 'enable: false' so the owner sets up storage first. A
        // config.yml written before 0.3.1 has no such key and keeps running.
        if (!getConfig().getBoolean("enable", true)) {
            getLogger().warning("Plugin is set to 'enable: false' in config.yml. Shutting down MCAchievement...");
            getServer().getPluginManager().disablePlugin(this);
            return;
        }

        try {
            this.provider = startProvider();
        } catch (final RuntimeException failure) {
            getLogger().log(Level.SEVERE, "Could not start the achievement service; disabling.", failure);
            getServer().getPluginManager().disablePlugin(this);
            return;
        }

        getServer().getServicesManager()
                .register(MCAchievementProvider.class, this.provider, this, ServicePriority.Normal);
        getServer().getPluginManager().registerEvents(new PlayerQuitListener(this.provider, getLogger()), this);
        // Optional: MCAgents is a soft dependency, bound by reflection.
        MCAgentsToolRegistrar.register(new BukkitAchievementToolPort(this, this.provider), getLogger());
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
        if (this.store != null) {
            // Queued behind every pending write; not awaited, for the reason below.
            this.store.close();
            this.store = null;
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
    public AchievementService provider() {
        if (this.provider == null) {
            throw new IllegalStateException("MCAchievement is not enabled; there is no provider");
        }
        return this.provider;
    }

    /**
     * Assembles the service: the configured store, the cache in front of it, the
     * definitions from {@code config.yml}, the account binding, and the provider that ties
     * them together.
     *
     * @return the assembled provider
     */
    private AchievementService startProvider() {
        this.store = StorageConfig.open(getConfig(), getDataFolder());
        this.store.open().exceptionally(failure -> {
            getLogger().log(Level.SEVERE, "Could not prepare achievement storage; progress will not be saved.",
                    failure);
            return null;
        });

        final List<Achievement> definitions = AchievementsConfig.read(getConfig(), getLogger());
        getLogger().info(() -> "Loaded " + definitions.size() + " achievement definitions.");

        final PlayerAccounts accounts = AccountBinding.bind(this);
        final AchievementCache cache = new AchievementCache(this.store);
        return new AchievementService(new CachedAchievementRegistry(definitions), cache, this.store,
                Clock.systemUTC(), accounts);
    }
}
