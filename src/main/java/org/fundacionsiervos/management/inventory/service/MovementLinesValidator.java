package org.fundacionsiervos.management.inventory.service;

import org.fundacionsiervos.management.inventory.exception.InvalidMovementException;

import java.util.List;

final class MovementLinesValidator {
    private MovementLinesValidator() {}

    /** One line per product: repeated products must be merged by the client into a single line. */
    static void assertNoRepeatedProducts(List<Long> productIds) {
        if (productIds.stream().distinct().count() != productIds.size()) {
            throw new InvalidMovementException("Un producto no puede repetirse en más de una línea");
        }
    }
}
