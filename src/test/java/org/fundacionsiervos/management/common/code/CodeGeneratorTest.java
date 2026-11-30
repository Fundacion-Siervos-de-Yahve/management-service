package org.fundacionsiervos.management.common.code;

import org.fundacionsiervos.management.category.component.CategoryCodeFormatter;
import org.fundacionsiervos.management.supplier.component.SupplierCodeFormatter;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CodeGeneratorTest {
    private final CodeGenerator generator = new CodeGenerator();
    private final SupplierCodeFormatter supplierFormatter = new SupplierCodeFormatter();
    private final CategoryCodeFormatter categoryFormatter = new CategoryCodeFormatter();

    @Test
    @DisplayName("without a requested code, the first free number is used")
    void firstFreeNumber() {
        assertEquals("PR01", generator.generate(null, Set.of(), supplierFormatter));
        assertEquals("PR04", generator.generate(null, Set.of(1, 2, 3), supplierFormatter));
    }

    @Test
    @DisplayName("gaps are reused: with 01, 03 and 05 the next one is 02")
    void reusesGaps() {
        assertEquals("02", generator.generate(null, Set.of(1, 3, 5), categoryFormatter));
    }

    @Test
    @DisplayName("a requested number that is free is respected, in a gap or above the maximum")
    void respectsFreeRequestedNumber() {
        assertEquals("PR04", generator.generate("PR04", Set.of(1, 3, 5), supplierFormatter));
        assertEquals("PR09", generator.generate("PR09", Set.of(1, 3, 5), supplierFormatter));
    }

    @Test
    @DisplayName("a requested number that already exists is replaced by the first free one")
    void replacesUsedRequestedNumber() {
        assertEquals("PR02", generator.generate("PR05", Set.of(1, 3, 5), supplierFormatter));
    }

    @Test
    @DisplayName("a requested number below the first valid one is replaced")
    void replacesZero() {
        assertEquals("PR01", generator.generate("PR00", Set.of(), supplierFormatter));
    }

    @Test
    @DisplayName("numbers of three or more digits keep growing")
    void growsPastTwoDigits() {
        Set<Integer> used = new java.util.HashSet<>();
        for (int i = 1; i <= 99; i++) used.add(i);
        assertEquals("100", generator.generate(null, used, categoryFormatter));
    }

    @Test
    @DisplayName("codes outside the format are ignored when collecting used numbers")
    void ignoresMalformedCodes() {
        Set<Integer> used = generator.usedNumbers(List.of("PR01", "XX9", "PR", "PR03"), supplierFormatter);
        assertEquals(Set.of(1, 3), used);
        assertTrue(generator.usedNumbers(List.of(), supplierFormatter).isEmpty());
    }
}
