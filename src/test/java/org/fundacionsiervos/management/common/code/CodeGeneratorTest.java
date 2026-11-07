package org.fundacionsiervos.management.common.code;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import java.util.function.Predicate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class CodeGeneratorTest {

    private CodeGenerator codeGenerator;

    @Mock
    private CodeFormatter codeFormatter;

    @Mock
    private Predicate<String> codeExists;

    @BeforeEach
    void setUp() {
        codeGenerator = new CodeGenerator();
    }

    @Test
    @DisplayName("Should use next available number when requested code is null")
    void shouldFormatNextAvailableNumberWhenRequestedCodeIsNull() {
        // Arrange
        String requestedCode = null;
        int nextAvailableNumber = 5;

        when(codeFormatter.format(5)).thenReturn("PR05");

        // Act
        String result = codeGenerator.generate(requestedCode, nextAvailableNumber, codeExists, codeFormatter);

        // Assert
        assertEquals("PR05", result);
        verifyNoInteractions(codeExists);
        verify(codeFormatter).format(5);
    }

    @Test
    @DisplayName("Should accept requested code number when it is greater than next available and does not exist")
    void shouldAcceptRequestedCodeWhenGreaterAndNotExists() {
        // Arrange
        String requestedCode = "PR10";
        int nextAvailableNumber = 5;

        when(codeFormatter.extractNumericPart("PR10")).thenReturn(10);
        when(codeExists.test("PR10")).thenReturn(false);
        when(codeFormatter.format(10)).thenReturn("PR10");

        // Act
        String result = codeGenerator.generate(requestedCode, nextAvailableNumber, codeExists, codeFormatter);

        // Assert
        assertEquals("PR10", result);
        verify(codeFormatter).extractNumericPart("PR10");
        verify(codeExists).test("PR10");
        verify(codeFormatter).format(10);
    }

    @Test
    @DisplayName("Should accept requested code number when it is exactly equal to next available and does not exist")
    void shouldAcceptRequestedCodeWhenEqualToNextAvailableAndNotExists() {
        // Arrange
        String requestedCode = "PR05";
        int nextAvailableNumber = 5;

        when(codeFormatter.extractNumericPart("PR05")).thenReturn(5);
        when(codeExists.test("PR05")).thenReturn(false);
        when(codeFormatter.format(5)).thenReturn("PR05");

        // Act
        String result = codeGenerator.generate(requestedCode, nextAvailableNumber, codeExists, codeFormatter);

        // Assert
        assertEquals("PR05", result);
    }

    @Test
    @DisplayName("Should fallback to next available number when requested code number already exists in DB")
    void shouldFallbackToNextAvailableWhenRequestedCodeExists() {
        // Arrange
        String requestedCode = "PR10";
        int nextAvailableNumber = 5;

        when(codeFormatter.extractNumericPart("PR10")).thenReturn(10);
        when(codeExists.test("PR10")).thenReturn(true);
        when(codeFormatter.format(5)).thenReturn("PR05");

        // Act
        String result = codeGenerator.generate(requestedCode, nextAvailableNumber, codeExists, codeFormatter);

        // Assert
        assertEquals("PR05", result);
        verify(codeFormatter).format(5); // Asegura que formateó el consecutivo, ignorando el 10
    }

    @Test
    @DisplayName("Should fallback to next available number when requested code number is lower than next available")
    void shouldFallbackToNextAvailableWhenRequestedCodeNumberIsLower() {
        // Arrange
        String requestedCode = "PR02";
        int nextAvailableNumber = 5;

        when(codeFormatter.extractNumericPart("PR02")).thenReturn(2);
        when(codeExists.test("PR02")).thenReturn(false);
        when(codeFormatter.format(5)).thenReturn("PR05");

        // Act
        String result = codeGenerator.generate(requestedCode, nextAvailableNumber, codeExists, codeFormatter);

        // Assert
        assertEquals("PR05", result);
        verify(codeFormatter).format(5);
    }
}
