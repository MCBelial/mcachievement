package io.github.mcbelial.mcachievement.common;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Guards the storage boundary.
 *
 * <p>The server modules may reach storage only through
 * {@link AchievementStorage} and the {@code api.storage} contract it returns. Java cannot
 * express "public within this Gradle project", so the boundary is enforced here: this test
 * reads the server modules' <em>sources</em> and fails the build when one of them names a
 * storage internal.
 *
 * <p>When it fails, the fix is to add whatever the caller needs to
 * {@link AchievementStorage} rather than to relax the rule. A server module that can
 * construct a backend directly can also hold its connections open, choose the backend for a
 * server it does not own, or reach past the contract into backend-specific types — and none
 * of that would show up as a dependency change.
 */
class ArchitectureBoundaryTest {

    /**
     * Where server code lives, relative to this module: {@code bukkit}, and anything a
     * module under {@code platforms} may hold.
     */
    private static final List<Path> SERVER_SOURCE_ROOTS = List.of(
        Path.of("../bukkit/src/main/java"), Path.of("../platforms"));

    /**
     * Identifiers no server source may mention: the concrete backends and the packages
     * they live in. The {@code AchievementStorage} facade is the way in and is deliberately
     * not listed.
     */
    private static final Pattern FORBIDDEN = Pattern.compile(
        "\\b(InMemoryAchievementStore|SqlAchievementStore|CentralAchievementStore|StorageException)\\b"
            + "|io\\.github\\.mcbelial\\.mcachievement\\.common\\.(storage|central)\\b");

    @Test
    @DisplayName("Server code reaches storage only through the AchievementStorage facade")
    void serverCodeDoesNotTouchStorageInternals() throws IOException {
        final List<String> violations = new ArrayList<>();

        for (final Path source : serverSources()) {
            final List<String> lines = Files.readAllLines(source);
            for (int index = 0; index < lines.size(); index++) {
                final String line = lines.get(index);
                // A mention inside a comment is documentation, not a dependency.
                if (FORBIDDEN.matcher(stripComment(line)).find()) {
                    violations.add(source + ":" + (index + 1) + "  " + line.trim());
                }
            }
        }

        assertTrue(violations.isEmpty(),
            "Server code must go through AchievementStorage instead of naming storage internals:\n"
                + String.join("\n", violations));
    }

    @Test
    @DisplayName("The scan reads the server code")
    void theScanReadsTheServerCode() throws IOException {
        // Reading no files looks exactly like a clean pass.
        assertTrue(serverSources().stream().anyMatch(path -> path.toString().contains("bukkit")),
            "No sources found under " + SERVER_SOURCE_ROOTS);
    }

    @Test
    @DisplayName("Naming the facade from a platform module does not trip the rule")
    void theFacadeIsNotItselfForbidden() {
        // Guards the rule against being widened until obeying it is impossible. AchievementStorage
        // necessarily names the backends — constructing them is its entire job — so scanning its
        // own source proves nothing. What has to hold is the other direction: a platform module
        // doing the right thing must not match.
        final String theWayItShouldLook =
            "import io.github.mcbelial.mcachievement.common.AchievementStorage;";

        assertTrue(!FORBIDDEN.matcher(theWayItShouldLook).find(),
            "A platform module importing AchievementStorage matches the forbidden pattern. The facade"
                + " is the only sanctioned way into the storage layer, so the pattern now rejects the"
                + " fix it is meant to force.");

        assertTrue(!FORBIDDEN.matcher("AchievementStorage.open(AchievementStorage.Backend.MEMORY)").find(),
            "Using the facade matches the forbidden pattern, for the same reason.");
    }

    @Test
    @DisplayName("The provider is an API file and does no work of its own")
    void theProviderOnlyDelegates() throws IOException {
        final String code = Files.readString(Path.of(
                "src/main/java/io/github/mcbelial/mcachievement/common/MCAchievementProvider.java"))
            .replaceAll("(?s)/\\*.*?\\*/|//[^\n]*", "");
        final Pattern work = Pattern.compile(
            "for \\(|while \\(|\\.stream\\(\\)|synchronized|new Thread|static [^(;=]*\\binstance\\b");

        assertTrue(!work.matcher(code).find(), "Move the work to its own class and call it from the provider");
    }

    private static List<Path> serverSources() throws IOException {
        final List<Path> sources = new ArrayList<>();
        for (final Path root : SERVER_SOURCE_ROOTS) {
            try (Stream<Path> files = Files.walk(root)) {
                files.filter(path -> path.toString().endsWith(".java")).forEach(sources::add);
            }
        }
        return sources;
    }

    /**
     * Removes a trailing line comment and any whole-line comment body, so prose naming a
     * backend does not count as a dependency on one.
     *
     * @param line one source line
     * @return the code portion of the line
     */
    private static String stripComment(final String line) {
        final String trimmed = line.trim();
        if (trimmed.startsWith("//") || trimmed.startsWith("*") || trimmed.startsWith("/*")) {
            return "";
        }

        final int comment = line.indexOf("//");
        return comment >= 0 ? line.substring(0, comment) : line;
    }
}
