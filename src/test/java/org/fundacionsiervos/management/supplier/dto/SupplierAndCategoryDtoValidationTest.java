package org.fundacionsiervos.management.supplier.dto;

import jakarta.validation.Validation;
import jakarta.validation.Validator;
import org.fundacionsiervos.management.category.dto.CategoryRequestDTO;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class SupplierAndCategoryDtoValidationTest {

    private static final Validator VALIDATOR = Validation.buildDefaultValidatorFactory().getValidator();

    @Test
    @DisplayName("supplier: code is optional, PR + digits when present")
    void supplierCode() {
        assertTrue(VALIDATOR.validate(new SupplierRequestDTO(null, "Proveedor")).isEmpty());
        assertTrue(VALIDATOR.validate(new SupplierRequestDTO("PR05", "Proveedor")).isEmpty());
        assertFalse(VALIDATOR.validate(new SupplierRequestDTO("XX05", "Proveedor")).isEmpty());
        assertFalse(VALIDATOR.validate(new SupplierRequestDTO("PR", "Proveedor")).isEmpty());
    }

    @Test
    @DisplayName("supplier: name is required")
    void supplierName() {
        assertFalse(VALIDATOR.validate(new SupplierRequestDTO(null, " ")).isEmpty());
        assertFalse(VALIDATOR.validate(new SupplierRequestDTO(null, null)).isEmpty());
    }

    @Test
    @DisplayName("category: code is optional, at least 2 digits when present")
    void categoryCode() {
        assertTrue(VALIDATOR.validate(new CategoryRequestDTO(null, "Pinturas")).isEmpty());
        assertTrue(VALIDATOR.validate(new CategoryRequestDTO("05", "Pinturas")).isEmpty());
        assertTrue(VALIDATOR.validate(new CategoryRequestDTO("123", "Pinturas")).isEmpty());
        assertFalse(VALIDATOR.validate(new CategoryRequestDTO("5", "Pinturas")).isEmpty());
        assertFalse(VALIDATOR.validate(new CategoryRequestDTO("ab", "Pinturas")).isEmpty());
    }

    @Test
    @DisplayName("category: name is required")
    void categoryName() {
        assertFalse(VALIDATOR.validate(new CategoryRequestDTO(null, " ")).isEmpty());
    }
}
