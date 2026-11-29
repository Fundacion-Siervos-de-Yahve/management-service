package org.fundacionsiervos.management.category.component;

import org.fundacionsiervos.management.common.exception.InvalidCodeException;

import org.fundacionsiervos.management.common.code.CodeFormatter;
import org.springframework.stereotype.Component;

@Component
public class CategoryCodeFormatter implements CodeFormatter {
    private static final int MIN_DIGITS = 2;
    private static final String FORMAT_RULE = "%0" + MIN_DIGITS + "d";
    private static final String VALIDATION_RULE = "\\d{" + MIN_DIGITS + ",}";

    @Override
    public String format(int code) {
        return String.format(FORMAT_RULE, code);
    }

    @Override
    public int extractNumericPart(String code) {
        if (code == null
                || !code.matches(VALIDATION_RULE)) {
            throw new InvalidCodeException("Invalid category code: " + code);
        }

        return Integer.parseInt(code);
    }

    /** Parses a numeric code sent by the client, failing with a 400-mapped exception when it is not a number. */
    public int parseNumber(String rawCode) {
        try {
            return Integer.parseInt(rawCode.trim());
        } catch (NumberFormatException | NullPointerException exception) {
            throw new InvalidCodeException("El código '" + rawCode + "' no es numérico", exception);
        }
    }
}
