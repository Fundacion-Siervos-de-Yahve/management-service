package org.fundacionsiervos.management.supplier.component;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.NullAndEmptySource;

import static org.junit.jupiter.api.Assertions.assertEquals;

class SupplierCodeFormatterTest {

    private final SupplierCodeFormatter formatter = new SupplierCodeFormatter();

    @Test
    @DisplayName("Should correctly format numeric code with prefix and padding")
    void shouldFormatCodeCorrectly() {
        assertEquals("PR05", formatter.format(5));
        assertEquals("PR99", formatter.format(99));
        assertEquals("PR100", formatter.format(100));
    }

    @ParameterizedTest
    @CsvSource({
            "PR01, 1",
            "PR99, 99",
            "PR105, 105"
    })
    @DisplayName("Should extract numeric part from valid codes")
    void shouldExtractNumericPartFromValidCodes(String inputCode, int expectedNumeric) {
        assertEquals(expectedNumeric, formatter.extractNumericPart(inputCode));
    }

    @ParameterizedTest
    @NullAndEmptySource
    @CsvSource({
            "P",
            "PR",
            "PRXX",
            "ABC12",
    })
    @DisplayName("Should return 0 when code is null, empty, or has an invalid format (Edge Cases)")
    void shouldReturnZeroForInvalidCodes(String invalidCode) {
        assertEquals(0, formatter.extractNumericPart(invalidCode));
    }
}
