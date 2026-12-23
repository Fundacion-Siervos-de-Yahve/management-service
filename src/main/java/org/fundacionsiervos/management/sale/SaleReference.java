package org.fundacionsiervos.management.sale;

import java.util.Optional;

/** How a stock movement names the sales note that caused it, e.g. {@code N/V 12}. */
public final class SaleReference {
    private static final String MARK = "N/V ";

    private SaleReference() {}

    public static String of(int saleNumber) {
        return MARK + saleNumber;
    }

    public static Optional<Integer> numberIn(String reference) {
        if (reference == null || !reference.contains(MARK)) {
            return Optional.empty();
        }
        String number = reference.substring(reference.indexOf(MARK) + MARK.length()).trim();
        return number.matches("\\d+") ? Optional.of(Integer.valueOf(number)) : Optional.empty();
    }
}
