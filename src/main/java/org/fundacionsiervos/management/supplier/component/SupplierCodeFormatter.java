package org.fundacionsiervos.management.supplier.component;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

@Slf4j
@Component
public class SupplierCodeFormatter {
    private static final String PREFIX = "PR";
    private static final int MIN_DIGITS = 2;
    private static final String FORMAT_RULE = PREFIX + "%0" + MIN_DIGITS + "d";

    public String format(int code) {
        return String.format(FORMAT_RULE, code);
    }

    public int extractNumericPart(String code) {
        if (code == null || code.length() <= PREFIX.length()) {
            return 0;
        }
        try {
            return Integer.parseInt(code.substring(PREFIX.length()));
        } catch (NumberFormatException e) {
            log.warn("Bad code format: {}", code);
            return 0;
        }
    }
}
