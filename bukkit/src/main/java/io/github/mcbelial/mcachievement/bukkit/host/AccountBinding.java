package io.github.mcbelial.mcachievement.bukkit.host;

import io.github.mcbelial.mcachievement.common.account.PlayerAccounts;
import org.bukkit.plugin.Plugin;

/**
 * Decides once, on enable, which account a player's achievement progress
 * belongs to.
 *
 * <p>It belongs to the player. MCIdentity keeps one character per player UUID,
 * wearing one profession at a time, so the profession worn never moves a
 * player's progress.</p>
 */
public final class AccountBinding {

    private AccountBinding() {
    }

    /**
     * Resolves the account source.
     *
     * @param plugin The MCAchievement plugin.
     * @return The resolver every listener, command and tool uses.
     */
    public static PlayerAccounts bind(Plugin plugin) {
        plugin.getLogger().info("Achievement progress belongs to players.");
        return PlayerAccounts.players();
    }
}
