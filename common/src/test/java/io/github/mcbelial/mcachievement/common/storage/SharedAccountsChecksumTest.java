package io.github.mcbelial.mcachievement.common.storage;

import org.junit.jupiter.api.Test;

import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Pins the SHA-256 of the shared {@code accounts} statement. MCMultiverse, MCRealm and
 * every other plugin that shares the table carry the same statement, so a change here
 * alone fails the build. Change the shared table in every plugin in the same round.
 */
class SharedAccountsChecksumTest {

    private static final String SQLITE_SHA256 = "2ec386587f97449964726254eb6a87ab6600b5902960e07571fe85110fff7c1c";

    @Test
    void sharedStatementMatchesTheOtherPlugins() throws NoSuchAlgorithmException {
        final byte[] bytes = ProgressSchema.accountsStatement();
        final String actual = HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(bytes));
        assertEquals(SQLITE_SHA256, actual, ProgressSchema.ACCOUNTS_RESOURCE + " drifted from the shared statement");
    }
}
