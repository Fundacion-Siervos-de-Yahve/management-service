package org.fundacionsiervos.management.supplier.component;

import org.fundacionsiervos.management.common.exception.InvalidCodeException;

import lombok.extern.slf4j.Slf4j;
import org.fundacionsiervos.management.common.code.CodeFormatter;
import org.springframework.stereotype.Component;

import static org.fundacionsiervos.management.common.GlobalConstants.SUPPLIER_CODE_PREFIX;

@Slf4j
@Component
public class SupplierCodeFormatter implements CodeFormatter {
    private static final String PREFIX = SUPPLIER_CODE_PREFIX;
    private static final int MIN_DIGITS = 2;
    private static final String FORMAT_RULE = PREFIX + "%0" + MIN_DIGITS + "d";

    @Override
    public String format(int code) {
        return String.format(FORMAT_RULE, code);
    }

    @Override
    public int extractNumericPart(String code) {
        if (code == null
                || !code.startsWith(PREFIX)
                || code.length() <= PREFIX.length()) {
            throw new InvalidCodeException("Invalid supplier code: " + code);
        }

        try {
            return Integer.parseInt(code.substring(PREFIX.length()));
        } catch (NumberFormatException exception) {
            log.warn("Bad code format: {}", code);
            throw new InvalidCodeException("Invalid supplier code: " + code, exception);
        }
    }
}
