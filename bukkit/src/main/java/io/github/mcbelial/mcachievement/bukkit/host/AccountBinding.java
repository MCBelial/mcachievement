package io.github.mcbelial.mcachievement.bukkit.host;

import io.github.mcbelial.mcachievement.common.account.PlayerAccounts;
import org.bukkit.plugin.Plugin;

/**
 * Decides once, on enable, which account a player's achievement progress
 * belongs to.
 *
 * <p>MCIdentity is optional. Installed and bound, it belongs to the player's
 * active identity. Not installed, or installed but unbindable, it belongs to
 * the player: unlike a wallet, an achievement list has nothing at stake that is
 * worth going inert for.</p>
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
        Plugin host = plugin.getServer().getPluginManager().getPlugin(MCIdentityBridge.PLUGIN_NAME);
        if (host == null) {
            plugin.getLogger().info(MCIdentityBridge.PLUGIN_NAME
                + " is not installed; achievement progress belongs to players.");
            return PlayerAccounts.players();
        }
        return MCIdentityBridge.resolve(host, plugin.getLogger())
            .map(bridge -> {
                plugin.getLogger().info("Found " + MCIdentityBridge.PLUGIN_NAME
                    + "; achievement progress belongs to active identities.");
                return PlayerAccounts.identities(bridge);
            })
            .orElseGet(PlayerAccounts::players);
    }
}
