package org.fundacionsiervos.management.common;

public class GlobalConstants {
    private GlobalConstants() {}

    public static final String CODE_AUTO_GENERATED_WARNING =
            "El código solicitado '%s' no pudo ser asignado. " +
            "Se generó automáticamente el consecutivo disponible.";

    /** Code of the "Varios" category, created by migration V8. */
    public static final String DEFAULT_CATEGORY_CODE = "03";

    /** Escape character used when building LIKE patterns from user text. */
    public static final char LIKE_ESCAPE_CHAR = '!';

    public static final String CODE_MAX_LENGTH = "El código es demasiado largo (máximo 10 caracteres).";
}
