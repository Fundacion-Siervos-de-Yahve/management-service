package org.fundacionsiervos.management.common;

public class GlobalConstants {
    private GlobalConstants() {}

    public static final String CODE_AUTO_GENERATED_WARNING =
            "El código solicitado '%s' no pudo ser asignado. " +
            "Se generó automáticamente el consecutivo disponible.";

    /** Prefix of every supplier code; it is not part of the article code stored in the database. */
    public static final String SUPPLIER_CODE_PREFIX = "PR";

    /** Code of the fixed Quito supplier, created by migration V11. */
    public static final String QUITO_SUPPLIER_CODE = "PR01";

    /** Code of the "Varios" category, created by migration V8. */
    public static final String DEFAULT_CATEGORY_CODE = "03";

    /** Escape character used when building LIKE patterns from user text. */
    public static final char LIKE_ESCAPE_CHAR = '!';

    public static final String PRODUCT_CATEGORY_CHANGE_WARNING =
            "Al cambiar la categoría, el código del artículo cambió de %s a %s.";

    public static final String CODE_MAX_LENGTH = "El código es demasiado largo (máximo 10 caracteres).";
}
