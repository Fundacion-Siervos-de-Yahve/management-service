package org.fundacionsiervos.management.supplier.component;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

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
    @NullSource
    @DisplayName("Should reject a null supplier code")
    void shouldRejectNullCode(String nullCode) {
        assertThrows(
                IllegalArgumentException.class,
                () -> formatter.extractNumericPart(nullCode)
        );
    }

    @ParameterizedTest
    @ValueSource(strings = {"P", "PR", "PRXX", "ABC12", ""})
    @DisplayName("Should throw IllegalArgumentException when code format is wrong")
    void shouldThrowExceptionForInvalidCodes(String invalidCode) {
        assertThrows(IllegalArgumentException.class, () ->
                formatter.extractNumericPart(invalidCode)
        );
    }
}
