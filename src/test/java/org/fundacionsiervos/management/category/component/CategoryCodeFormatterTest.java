package org.fundacionsiervos.management.category.component;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import static org.junit.jupiter.api.Assertions.*;

class CategoryCodeFormatterTest {

    private CategoryCodeFormatter formatter;

    @BeforeEach
    void setUp() {
        formatter = new CategoryCodeFormatter();
    }

    @Nested
    @DisplayName("Format Methods Tests")
    class FormatTests {

        @ParameterizedTest(name = "Should format {0} into \"{1}\"")
        @CsvSource({
                "1,   01",
                "9,   09",
                "10,  10",
                "99,  99",
                "100, 100"
        })
        void shouldFormatNumericCodeCorrectly(int input, String expected) {
            // Act
            String result = formatter.format(input);

            // Assert
            assertEquals(expected, result);
        }
    }

    @Nested
    @DisplayName("Extract Numeric Part Tests")
    class ExtractNumericPartTests {

        @ParameterizedTest(name = "Should extract {1} from string \"{0}\"")
        @CsvSource({
                "01,  1",
                "09,  9",
                "10,  10",
                "150, 150"
        })
        void shouldExtractNumericPartValidCodes(String input, int expected) {
            // Act
            int result = formatter.extractNumericPart(input);

            // Assert
            assertEquals(expected, result);
        }

        @Test
        @DisplayName("Should throw IllegalArgumentException when code is null")
        void shouldThrowExceptionWhenCodeIsNull() {
            // Act & Assert
            IllegalArgumentException exception = assertThrows(
                    IllegalArgumentException.class,
                    () -> formatter.extractNumericPart(null)
            );
            assertTrue(exception.getMessage().contains("Invalid category code: null"));
        }

        @ParameterizedTest(name = "Should throw IllegalArgumentException for invalid format: \"{0}\"")
        @ValueSource(strings = {
                "",         // Vacío
                " ",        // Espacio en blanco
                "1",        // Menos de los dígitos mínimos (MIN_DIGITS = 2)
                "A1",       // Contiene letras al inicio
                "12B",      // Contiene letras al final
                "01-02",    // Caracteres especiales
                "-05"       // Números negativos formateados con signo
        })
        void shouldThrowExceptionForInvalidFormats(String invalidCode) {
            // Act & Assert
            IllegalArgumentException exception = assertThrows(
                    IllegalArgumentException.class,
                    () -> formatter.extractNumericPart(invalidCode)
            );
            assertTrue(exception.getMessage().contains("Invalid category code: " + invalidCode));
        }
    }
}
