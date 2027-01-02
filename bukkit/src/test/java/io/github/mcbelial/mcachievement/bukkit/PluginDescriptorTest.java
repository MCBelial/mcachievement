package io.github.mcbelial.mcachievement.bukkit;

import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.java.JavaPlugin;
import org.junit.jupiter.api.Test;

import java.io.InputStreamReader;
import java.lang.reflect.Modifier;
import java.nio.charset.StandardCharsets;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Checks the {@code plugin.yml} of the universal jar against the code it ships with.
 */
class PluginDescriptorTest {

    private final YamlConfiguration descriptor = YamlConfiguration.loadConfiguration(new InputStreamReader(
            getClass().getResourceAsStream("/plugin.yml"), StandardCharsets.UTF_8));

    @Test
    void theMainClassIsAConcretePlugin() throws ClassNotFoundException {
        final Class<?> main = Class.forName(this.descriptor.getString("main"), false, getClass().getClassLoader());

        assertTrue(JavaPlugin.class.isAssignableFrom(main));
        assertFalse(Modifier.isAbstract(main.getModifiers()));
        assertTrue(this.descriptor.getBoolean("folia-supported"));
    }

    @Test
    void onlyMCLibsIsRequired() {
        assertEquals(List.of("MCLibs"), this.descriptor.getStringList("depend"));
        assertEquals(List.of("MCAgents", "MCMultiverse", "MCRealm"), this.descriptor.getStringList("softdepend"));
    }

    @Test
    void everyToolNodeIsDeclared() {
        // An undeclared node silently gets Bukkit's op default.
        assertDefault("mcbelial.mcachievement.tool.achievement_list", "true");
        assertDefault("mcbelial.mcachievement.tool.achievement_get_my_progress", "true");
        assertDefault("mcbelial.mcachievement.tool.achievement_info", "true");
        for (final String tool : List.of("create", "edit", "delete", "award", "revoke", "reward_retry",
                "list_rewards", "reward_schema")) {
            assertDefault("mcbelial.mcachievement.tool.achievement_" + tool, "op");
        }
    }

    @Test
    void everySubcommandOpensTheCommandAndHasItsNode() {
        final String prefix = "mcbelial.mcachievement.command.";
        // Any one of the nodes is enough for the command itself.
        final List<String> nodes = List.of(this.descriptor.getString("commands.mcachievement.permission").split(";"));
        for (final String word : List.of("list", "progress", "info")) {
            assertDefault(prefix + word, "true");
            assertTrue(nodes.contains(prefix + word), word);
        }
        for (final String word : List.of("create", "edit", "delete", "award", "revoke", "reward")) {
            assertDefault(prefix + word, "op");
            assertTrue(nodes.contains(prefix + word), word);
        }
        assertDefault(prefix + "version", "op");
        assertDefault(prefix + "settings", "op");
        assertDefault(prefix + "log", "op");
        assertDefault(prefix + "ask", "true");
        assertDefault(prefix + "chat", "true");
    }

    private void assertDefault(final String node, final String expected) {
        assertEquals(expected, this.descriptor.getString("permissions." + node + ".default"), node);
    }
}
