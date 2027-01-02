package io.github.mcbelial.mcachievement.common.actions;

import java.util.concurrent.CompletableFuture;

/** Texts several actions answer with. A refusal starts with {@code Error}. */
final class Answers {

    private Answers() {
    }

    static CompletableFuture<String> of(final String text) {
        return CompletableFuture.completedFuture(text);
    }

    static String unknown(final String id) {
        return "Error: Unknown achievement '" + id + "'. List the achievements for the ids.";
    }
}
