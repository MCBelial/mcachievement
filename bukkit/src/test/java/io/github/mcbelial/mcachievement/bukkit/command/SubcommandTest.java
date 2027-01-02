package io.github.mcbelial.mcachievement.bukkit.command;

import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SubcommandTest {

    private static Map<String, Object> parse(Subcommand subcommand, String line) {
        return subcommand.parse(line.split(" ")).orElseThrow().arguments();
    }

    @Test
    void readsTheWordsAsArguments() {
        assertEquals(Map.of("id", "zombies", "trigger", "kill", "target", "zombie", "count", "100",
                "name", "Zombie slayer"), parse(Subcommand.CREATE, "create zombies kill:zombie 100 Zombie slayer"));
        assertEquals(Map.of("id", "zombies", "add_reward",
                        "{\"tool\":\"title_give\",\"arguments\":{\"player\": \"{player}\"}}"),
                parse(Subcommand.EDIT, "edit zombies reward title_give {\"player\": \"{player}\"}"));
        assertEquals("retry", Subcommand.REWARD.parse("reward retry Steve zombies".split(" ")).orElseThrow().action());
        assertTrue(Subcommand.EDIT.parse("edit zombies reward title_give".split(" ")).isEmpty());
        assertTrue(Subcommand.AWARD.parse("award Steve".split(" ")).isEmpty());
    }
}
