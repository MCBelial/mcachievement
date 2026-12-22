package io.github.mcbelial.mcachievement.bukkit;

import io.github.mcbelial.mcachievement.api.MCAchievementProvider;
import io.github.mcbelial.mcachievement.api.model.Achievement;
import io.github.mcbelial.mcachievement.api.storage.AchievementStore;
import io.github.mcbelial.mcachievement.bukkit.bridge.BukkitAchievementToolPort;
import io.github.mcbelial.mcachievement.bukkit.config.AchievementsConfig;
import io.github.mcbelial.mcachievement.bukkit.config.StorageConfig;
import io.github.mcbelial.mcachievement.bukkit.listener.PlayerQuitListener;
import io.github.mcbelial.mcachievement.common.AchievementService;
import io.github.mcbelial.mcachievement.common.cache.AchievementCache;
import io.github.mcbelial.mcachievement.common.registry.CachedAchievementRegistry;
import io.github.mcbelial.mcachievement.tools.AchievementTools;
import io.github.mcengine.mclibs.bukkit.agent.AgentServices;
import org.bukkit.plugin.ServicePriority;
import org.bukkit.plugin.java.JavaPlugin;

import java.time.Clock;
import java.util.List;
import java.util.logging.Level;

/**
 * MCAchievement's entry point on SpigotMC, PaperMC and Folia.
 *
 * <p>The provider is published through Bukkit's {@code ServicesManager}, which is how a
 * third-party plugin obtains it: it asks for {@link MCAchievementProvider} rather than
 * constructing anything, and so is unaffected by this class's internals.
 */
public final class MCAchievementPlugin extends JavaPlugin {

    private AchievementService provider;
    private AchievementStore store;

    @Override
    public void onEnable() {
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
        registerAgentTools();
        getLogger().info("MCAchievement is enabled. Third-party plugins can request "
                + MCAchievementProvider.class.getName() + " from the services manager.");
    }

    /**
     * Hands the AI tools to MCAgents, when it is running.
     */
    private void registerAgentTools() {
        AgentServices.find(this).ifPresent(service ->
                service.registerCategory(AchievementTools.CATEGORY, AchievementTools.CATEGORY_DESCRIPTION));
        AgentServices.register(this, AchievementTools.create(new BukkitAchievementToolPort(this, this.provider)));
    }

    @Override
    public void onDisable() {
        // Unregister first: a provider handed out after this point would outlive its store.
        if (this.provider != null) {
            getServer().getServicesManager().unregister(MCAchievementProvider.class, this.provider);
            this.provider = null;
        }
        if (this.store != null) {
            // Queued behind every pending write, and not awaited: onDisable runs on a game
            // thread, which must never block.
            this.store.close();
            this.store = null;
        }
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
     * definitions from {@code config.yml}, and the provider that ties them together.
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

        return new AchievementService(new CachedAchievementRegistry(definitions),
                new AchievementCache(this.store), this.store, Clock.systemUTC());
    }
}
