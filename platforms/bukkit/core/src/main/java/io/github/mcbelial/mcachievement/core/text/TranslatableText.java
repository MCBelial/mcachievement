package io.github.mcbelial.mcachievement.core.text;

import net.kyori.adventure.text.Component;

import java.util.Objects;

/**
 * Builds every user-facing string as a translatable component with an English fallback
 * supplied in code.
 *
 * <p>Two things are required of user-facing text here, and they pull in opposite
 * directions. A server owner wants their players to see the plugin in their own language,
 * which means the text must be a translation <em>key</em> the client's resource pack can
 * resolve. Everyone else — a player with no resource pack, a server that never had one, a
 * log line, a test — needs the sentence to still be readable. Adventure's translatable
 * component carries both: a key to translate, and a fallback to render when the key is not
 * translated.
 *
 * <p>So a message is written <strong>once</strong>, as a key plus the English that ships
 * beside it in this file, and never as a bare English literal that a translator cannot
 * reach. The fallback is not a debug aid or a TODO; it is the text every untranslated
 * player sees, and it is therefore held to the same standard as any other copy.
 *
 * <p>Keys are dotted, lowercase, and rooted at the plugin: {@code mcachievement.command.*},
 * {@code mcachievement.menu.*}, {@code mcachievement.message.*}.
 */
public final class TranslatableText {

    private TranslatableText() {
        throw new UnsupportedOperationException("TranslatableText is a factory and is never constructed");
    }

    /**
     * Builds a message that needs no interpolated value.
     *
     * @param key      the translation key
     * @param fallback the English text to render when the key is not translated
     * @return the component
     */
    public static Component of(final String key, final String fallback) {
        return Component.translatable(requireKey(key), requireFallback(fallback));
    }

    /**
     * Builds a message whose translation takes one or more placeholders.
     *
     * <p>The placeholders are positional: the first argument fills the first {@code %s} in
     * the translated string, and likewise in the fallback. Arguments are rendered as plain
     * text rather than interpolated into the fallback, so a value containing a percentage
     * sign cannot corrupt the surrounding sentence.
     *
     * @param key      the translation key
     * @param fallback the English text to render when the key is not translated
     * @param args     values substituted into the key's placeholders
     * @return the component
     */
    public static Component of(final String key, final String fallback, final Object... args) {
        Objects.requireNonNull(args, "args must not be null");
        final Component[] placeholders = new Component[args.length];
        for (int index = 0; index < args.length; index++) {
            placeholders[index] = Component.text(String.valueOf(args[index]));
        }
        return Component.translatable(requireKey(key), requireFallback(fallback), placeholders);
    }

    /**
     * Builds a message of the shape {@code prefix + value + suffix}, where the prefix and
     * the suffix are independently translatable.
     *
     * <p>This exists because the commonest sentence in a plugin is a label with a number in
     * it — a score, a count, a countdown. Splitting it this way lets a translator reorder
     * the label and the trailing text to suit their language, which a single
     * {@code "Remaining points: %d."} key cannot: the number's position is baked into the
     * English.
     *
     * <p>The value is passed as a placeholder of the prefix rather than spliced into its
     * fallback text, so the value sits between the two translations as a translatable
     * component itself and can be styled independently.
     *
     * @param prefixKey      translation key for the text before the value
     * @param prefixFallback English text before the value, when untranslated
     * @param value          the value to place between them
     * @param suffixKey      translation key for the text after the value
     * @param suffixFallback English text after the value, when untranslated
     * @return the component
     */
    public static Component value(
            final String prefixKey,
            final String prefixFallback,
            final Object value,
            final String suffixKey,
            final String suffixFallback) {

        return of(prefixKey, prefixFallback, value)
                .append(of(suffixKey, suffixFallback));
    }

    private static String requireKey(final String key) {
        return Objects.requireNonNull(key, "translation key must not be null");
    }

    private static String requireFallback(final String fallback) {
        return Objects.requireNonNull(fallback, "English fallback must not be null");
    }
}
