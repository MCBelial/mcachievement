package io.github.mcbelial.mcachievement.bukkit.bridge;

import io.github.mcbelial.mcachievement.tools.AchievementTools;
import io.github.mcbelial.mcachievement.tools.AchievementToolPort;
import io.github.mcbelial.mcachievement.tools.MCAgentsToolAdapter;
import io.github.mcbelial.mcachievement.tools.PluginTool;

import org.bukkit.Bukkit;
import org.bukkit.plugin.Plugin;

import java.lang.reflect.Method;
import java.util.List;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Registers MCAchievement's AI tools with MCAgents, when MCAgents is installed.
 *
 * <p>MCAgents is optional and is never compiled against: its provider, its
 * {@code AITool} interface, and {@code registerTool} are all resolved through
 * the MCAgents plugin's own classloader at enable time. {@code softdepend:
 * [MCAgents]} in {@code plugin.yml} makes MCAgents enable first and its
 * classes reachable. Without MCAgents one info line is logged; any reflective
 * failure logs one warning; either way MCAchievement carries on.</p>
 */
public final class MCAgentsToolRegistrar {

    /**
     * The MCAgents plugin name, as declared in its {@code plugin.yml}.
     */
    public static final String PLUGIN_NAME = "MCAgents";

    private MCAgentsToolRegistrar() {
    }

    /**
     * Registers every MCAchievement tool with MCAgents.
     *
     * @param port   The achievement view the tools work through.
     * @param logger The plugin logger.
     * @return The number of tools registered; {@code 0} when MCAgents is absent or the binding failed.
     */
    public static int register(AchievementToolPort port, Logger logger) {
        Plugin mcagents = Bukkit.getPluginManager().getPlugin(PLUGIN_NAME);
        if (mcagents == null || !mcagents.isEnabled()) {
            logger.info("MCAgents not found; MCAchievement AI tools are not registered.");
            return 0;
        }

        List<PluginTool> tools = AchievementTools.create(port);
        try {
            Object provider = mcagents.getClass().getMethod("getProvider").invoke(mcagents);
            if (provider == null) {
                throw new IllegalStateException("MCAgents has no provider (it failed to enable)");
            }
            Class<?> aiTool = Class.forName(MCAgentsToolAdapter.AI_TOOL_CLASS, false,
                    mcagents.getClass().getClassLoader());
            Method registerTool = provider.getClass().getMethod("registerTool", aiTool);

            registerCategory(provider);
            for (PluginTool tool : tools) {
                registerTool.invoke(provider, MCAgentsToolAdapter.createProxy(aiTool, tool));
            }
            logger.info("Registered " + tools.size() + " MCAchievement AI tools with MCAgents.");
            return tools.size();
        } catch (ReflectiveOperationException | RuntimeException | LinkageError failure) {
            logger.log(Level.WARNING, "Could not register MCAchievement AI tools with MCAgents; continuing without them: "
                    + failure);
            return 0;
        }
    }

    /**
     * Files the tools under their own MCAgents category when this MCAgents
     * version can register one; older versions simply skip it.
     */
    private static void registerCategory(Object provider) throws ReflectiveOperationException {
        Method registerCategory;
        try {
            registerCategory = provider.getClass().getMethod("registerCategory", String.class, String.class);
        } catch (NoSuchMethodException unsupported) {
            return;
        }
        registerCategory.invoke(provider, AchievementTools.CATEGORY, AchievementTools.CATEGORY_DESCRIPTION);
    }
}
