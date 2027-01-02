package io.github.mcbelial.mcachievement.common;

import io.github.mcengine.mclibs.api.account.Account;
import io.github.mcengine.mclibs.api.account.AccountTypes;
import io.github.mcengine.mclibs.api.account.PlayerScopes;

import java.util.Optional;
import java.util.UUID;
import java.util.function.Supplier;

/**
 * Which scope, such as a realm of MCRealm, progress of an account counts in.
 */
public final class AccountScopes {

    private final Supplier<PlayerScopes> service;

    /**
     * @param service looks the service up on each call; answers null when none is registered
     */
    public AccountScopes(final Supplier<PlayerScopes> service) {
        this.service = service;
    }

    /**
     * @param account the account
     * @return the scope; empty text without scopes and for an account that is no player; no value for a
     *         player whose scope is not known, such as an offline one
     */
    public Optional<String> of(final Account account) {
        final PlayerScopes scopes = this.service.get();
        if (scopes == null || !AccountTypes.PLAYER.equals(account.type())) {
            return Optional.of("");
        }
        return scopes.scopeOf(account.uuid()).map(UUID::toString);
    }
}
