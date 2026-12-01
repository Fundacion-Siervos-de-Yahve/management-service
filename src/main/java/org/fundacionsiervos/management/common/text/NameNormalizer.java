package org.fundacionsiervos.management.common.text;

import java.text.Normalizer;
import java.util.Locale;

/** Compares names the way a person would: without capitals, accents or repeated spaces. */
public final class NameNormalizer {
    private static final String COMBINING_MARKS = "\\p{M}+";
    private static final String WHITESPACE = "\\s+";
    private static final String SINGLE_SPACE = " ";

    private NameNormalizer() {}

    public static String comparable(String name) {
        if (name == null) {
            return "";
        }
        return Normalizer.normalize(name, Normalizer.Form.NFD)
                .replaceAll(COMBINING_MARKS, "")
                .toLowerCase(Locale.ROOT)
                .replaceAll(WHITESPACE, SINGLE_SPACE)
                .trim();
    }
}
