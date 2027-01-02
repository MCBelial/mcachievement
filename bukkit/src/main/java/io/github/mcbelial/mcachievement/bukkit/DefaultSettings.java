package io.github.mcbelial.mcachievement.bukkit;

/** Every setting of this plugin with its default. The database of MCLibs holds what differs. */
public final class DefaultSettings {

    /** YAML with a comment above each setting, which the AI reads. */
    public static final String YAML = """
        # What players are told in the chat. A change counts without a restart.
        alerts:
          # true or false: they unlocked an achievement.
          unlocked: true

        # -----------------------------------------------------------------------------
        #  Storage
        # -----------------------------------------------------------------------------
        #  type: sqlite (default, a file in the plugin folder), central (the MCEngine
        #  central server configured under central_server) or memory (lost on restart;
        #  for testing only).
        #
        #  Progress is keyed by account_type + account_uuid, as MCEconomy keys wallets.
        #  A player's progress belongs to the player (account_type "player").
        # -----------------------------------------------------------------------------
        database:
          type: sqlite
          sqlite:
            # File name inside the plugin data folder
            file: "mcachievement.db"

        # Central server keeping the progress for the whole network, used when
        # database.type is "central". Every game server on the network points at the
        # same MCEngine/server-axum deployment, version 1.0.0 or newer.
        central_server:
          # Base URL of the central server (no trailing slash). It must use https,
          # except for a server on this machine.
          url: "https://server.com"
          # An issued key of the central server ("mcc_..."), recommended: one per game
          # server, scoped to what its plugins need. It signs each request and is never
          # sent. The master key (MCCENTRAL_SERVER_API_KEY) works too.
          token: ""
          # HTTP request timeout in seconds
          timeout_seconds: 10
        """;

    private DefaultSettings() {
    }
}
