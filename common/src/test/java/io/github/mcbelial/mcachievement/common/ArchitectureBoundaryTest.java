package io.github.mcbelial.mcachievement.common;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Guards the storage boundary.
 *
 * <p>The platform modules may reach storage only through
 * {@link AchievementStorage} and the {@code api.storage} contract it returns. Java cannot
 * express "public within this Gradle project", so the boundary is enforced here: this test
 * reads the platform modules' <em>sources</em> and fails the build when one of them names a
 * storage internal.
 *
 * <p>When it fails, the fix is to add whatever the caller needs to
 * {@link AchievementStorage} rather than to relax the rule. A platform module that can
 * construct a backend directly can also hold its connections open, choose the backend for a
 * server it does not own, or reach past the contract into backend-specific types — and none
 * of that would show up as a dependency change.
 */
class ArchitectureBoundaryTest {

    /**
     * Source roots that must go through {@link AchievementStorage}, relative to this module.
     *
     * <p>One row per platform module. {@link #everyPlatformModuleIsCovered()} exists because
     * a module missing from this list is not a smaller list — it is a module whose sources
     * nothing here ever reads, which passes by reading nothing.
     */
    private static final String[] PLATFORM_SOURCE_ROOTS = {
        "../platforms/bukkit/core/src/main/java",
        "../platforms/bukkit/papermc/src/main/java",
        "../platforms/bukkit/foliamc/src/main/java",
        "../platforms/bukkit/engine/src/main/java"
    };

    /**
     * Where the platform modules live, relative to this module.
     */
    private static final Path PLATFORM_MODULE_ROOT = Path.of("../platforms/bukkit");

    /**
     * Identifiers no platform source may mention: the concrete backends and the package
     * they live in. The {@code AchievementStorage} facade is the way in and is deliberately
     * not listed.
     */
    private static final Pattern FORBIDDEN = Pattern.compile(
        "\\b(InMemoryAchievementStore|SqlAchievementStore|StorageException)\\b"
            + "|io\\.github\\.mcbelial\\.mcachievement\\.common\\.storage\\b");

    @Test
    @DisplayName("Platform modules reach storage only through the AchievementStorage facade")
    void platformModulesDoNotTouchStorageInternals() throws IOException {
        final List<String> violations = new ArrayList<>();

        for (final String root : PLATFORM_SOURCE_ROOTS) {
            final Path sourceRoot = Path.of(root);
            if (!Files.isDirectory(sourceRoot)) {
                // A declared root that is not there reads nothing, which is indistinguishable
                // from a clean pass. everyDeclaredRootExists() is what turns that into a
                // failure, so skipping here keeps the two concerns separate.
                continue;
            }

            try (Stream<Path> files = Files.walk(sourceRoot)) {
                files.filter(path -> path.toString().endsWith(".java")).forEach(path -> {
                    final List<String> lines;
                    try {
                        lines = Files.readAllLines(path);
                    } catch (final IOException failure) {
                        throw new UncheckedIOException(failure);
                    }

                    for (int index = 0; index < lines.size(); index++) {
                        final String line = lines.get(index);
                        // A mention inside a comment is documentation, not a dependency.
                        if (FORBIDDEN.matcher(stripComment(line)).find()) {
                            violations.add(path + ":" + (index + 1) + "  " + line.trim());
                        }
                    }
                });
            }
        }

        assertTrue(violations.isEmpty(),
            "Platform code must go through AchievementStorage instead of naming storage internals:\n"
                + String.join("\n", violations));
    }

    @Test
    @DisplayName("Every platform module has a row in PLATFORM_SOURCE_ROOTS")
    void everyPlatformModuleIsCovered() throws IOException {
        if (!Files.isDirectory(PLATFORM_MODULE_ROOT)) {
            // The layout changed. That is a separate problem from this rule, and failing on
            // it here would report a layout problem as a boundary problem.
            return;
        }

        final Set<String> declared = new LinkedHashSet<>();
        for (final String root : PLATFORM_SOURCE_ROOTS) {
            final String module = root.replaceAll("^\\.\\./platforms/bukkit/", "").split("/")[0];
            declared.add(module);
        }

        final List<String> missing = new ArrayList<>();
        try (Stream<Path> modules = Files.list(PLATFORM_MODULE_ROOT)) {
            modules.filter(path -> Files.isRegularFile(path.resolve("build.gradle")))
                .map(path -> path.getFileName().toString())
                .filter(module -> !declared.contains(module))
                .forEach(missing::add);
        }

        assertTrue(missing.isEmpty(),
            "Platform modules with a build.gradle but no row in PLATFORM_SOURCE_ROOTS: "
                + missing + ".\nThis test is not reading their sources, so a boundary violation there"
                + " would pass unnoticed. Add a row above, and a matching entry to the inputs.files"
                + " declaration in common/build.gradle.");
    }

    @Test
    @DisplayName("Every declared platform source root exists")
    void everyDeclaredRootExists() {
        final List<String> absent = new ArrayList<>();

        for (final String root : PLATFORM_SOURCE_ROOTS) {
            if (!Files.isDirectory(Path.of(root))) {
                absent.add(root);
            }
        }

        assertTrue(absent.isEmpty(),
            "Declared platform source roots that do not exist: " + absent
                + ".\nA root that is not there reads no files, which looks exactly like a clean pass.");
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