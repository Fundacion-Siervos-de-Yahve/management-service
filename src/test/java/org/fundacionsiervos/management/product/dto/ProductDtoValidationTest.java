package org.fundacionsiervos.management.product.dto;

import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import org.fundacionsiervos.management.product.entity.AcquisitionType;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class ProductDtoValidationTest {

    private static final Validator VALIDATOR = Validation.buildDefaultValidatorFactory().getValidator();

    private static BigDecimal bd(String v) {
        return v == null ? null : new BigDecimal(v);
    }

    private static <T> Set<ConstraintViolation<T>> validate(T dto) {
        return VALIDATOR.validate(dto);
    }

    private static <T> boolean violates(Set<ConstraintViolation<T>> violations, String property) {
        return violations.stream().anyMatch(v -> v.getPropertyPath().toString().equals(property));
    }

    private static ProductRequestDTO product(String code, String quito, AcquisitionType type, String sale, String cost) {
        return new ProductRequestDTO(code, quito, "Bandera", null, bd(sale), bd(cost), type, 1L, 1L);
    }

    @Nested
    @DisplayName("ProductRequestDTO")
    class ProductRequest {

        @Test
        @DisplayName("valid GYE product without code")
        void validGye() {
            assertTrue(validate(product(null, null, AcquisitionType.GYE_COMPRADA, "15", "10")).isEmpty());
        }

        @Test
        @DisplayName("valid QUITO product with quitoCode")
        void validQuito() {
            assertTrue(validate(product(null, "Q-100", AcquisitionType.QUITO, "15", "10")).isEmpty());
        }

        @Test
        @DisplayName("QUITO without quitoCode is rejected")
        void quitoWithoutCode() {
            assertFalse(validate(product(null, null, AcquisitionType.QUITO, "15", "10")).isEmpty());
        }

        @Test
        @DisplayName("quitoCode with a GYE type is rejected")
        void quitoCodeWithGye() {
            assertFalse(validate(product(null, "Q-100", AcquisitionType.GYE_COMPRADA, "15", "10")).isEmpty());
        }

        @Test
        @DisplayName("no quitoCode and no type is rejected")
        void noTypeAtAll() {
            assertFalse(validate(product(null, null, null, "15", "10")).isEmpty());
        }

        @Test
        @DisplayName("negative sale price and negative cost are rejected")
        void negativePrices() {
            var violations = validate(product(null, null, AcquisitionType.GYE_COMPRADA, "-1", "-2"));
            assertTrue(violates(violations, "salePrice"));
            assertTrue(violates(violations, "costPrice"));
        }

        @Test
        @DisplayName("sale lower than cost (negative utility) is rejected")
        void negativeUtility() {
            assertFalse(validate(product(null, null, AcquisitionType.GYE_COMPRADA, "5", "10")).isEmpty());
        }

        @Test
        @DisplayName("sale equal to cost (utility 0) is valid")
        void zeroUtility() {
            assertTrue(validate(product(null, null, AcquisitionType.GYE_COMPRADA, "10", "10")).isEmpty());
        }

        @Test
        @DisplayName("zero sale price and zero cost are valid")
        void zeroPrices() {
            assertTrue(validate(product(null, null, AcquisitionType.GYE_COMPRADA, "0", "0")).isEmpty());
        }

        @Test
        @DisplayName("missing prices produce field violations, not an exception")
        void missingPrices() {
            var violations = assertDoesNotThrow(
                    () -> validate(product(null, null, AcquisitionType.GYE_COMPRADA, null, null)));
            assertTrue(violates(violations, "salePrice"));
            assertTrue(violates(violations, "costPrice"));
        }

        @Test
        @DisplayName("blank name, missing category and supplier are rejected")
        void requiredFields() {
            var dto = new ProductRequestDTO(null, null, " ", null, bd("15"), bd("10"),
                    AcquisitionType.GYE_COMPRADA, null, null);
            var violations = validate(dto);
            assertTrue(violates(violations, "name"));
            assertTrue(violates(violations, "categoryId"));
            assertTrue(violates(violations, "supplierId"));
        }

        @Test
        @DisplayName("a non-numeric code is rejected")
        void nonNumericCode() {
            assertTrue(violates(validate(product("abc", null, AcquisitionType.GYE_COMPRADA, "15", "10")), "code"));
        }

        @Test
        @DisplayName("hasProductCode is safe with a null code")
        void hasProductCodeNull() {
            assertFalse(assertDoesNotThrow(() -> product(null, null, AcquisitionType.GYE_COMPRADA, "15", "10").hasProductCode()));
        }
    }

    @Nested
    @DisplayName("CreateVariantRequestDTO")
    class CreateVariant {

        @Test
        @DisplayName("valid with optional prices omitted")
        void validWithoutPrices() {
            assertTrue(validate(new CreateVariantRequestDTO(1L, 1L, "01", "Roja", null, null)).isEmpty());
        }

        @Test
        @DisplayName("blank variant, missing supplier and missing code are rejected")
        void requiredFields() {
            var violations = validate(new CreateVariantRequestDTO(null, 1L, " ", " ", null, null));
            assertTrue(violates(violations, "supplierId"));
            assertTrue(violates(violations, "productCode"));
            assertTrue(violates(violations, "variant"));
        }

        @Test
        @DisplayName("negative prices are rejected")
        void negativePrices() {
            var violations = validate(new CreateVariantRequestDTO(1L, 1L, "01", "Roja", bd("-1"), bd("-1")));
            assertTrue(violates(violations, "costPrice"));
            assertTrue(violates(violations, "salePrice"));
        }

        @Test
        @DisplayName("sale lower than cost is rejected when both are sent")
        void negativeUtility() {
            assertFalse(validate(new CreateVariantRequestDTO(1L, 1L, "01", "Roja", bd("10"), bd("5"))).isEmpty());
        }

        @Test
        @DisplayName("sale equal to cost is valid")
        void zeroUtility() {
            assertTrue(validate(new CreateVariantRequestDTO(1L, 1L, "01", "Roja", bd("10"), bd("10"))).isEmpty());
        }
    }

    @Nested
    @DisplayName("UpdateProductPricesRequestDTO")
    class UpdatePrices {

        @Test
        @DisplayName("only cost, only sale or both are valid")
        void validCombinations() {
            assertTrue(validate(new UpdateProductPricesRequestDTO(1L, 1L, "01", null, bd("5"), null)).isEmpty());
            assertTrue(validate(new UpdateProductPricesRequestDTO(1L, 1L, "01", null, null, bd("5"))).isEmpty());
            assertTrue(validate(new UpdateProductPricesRequestDTO(1L, 1L, "01", List.of(1L), bd("5"), bd("9"))).isEmpty());
        }

        @Test
        @DisplayName("zero prices are valid")
        void zeroPrices() {
            assertTrue(validate(new UpdateProductPricesRequestDTO(1L, 1L, "01", null, bd("0"), bd("0"))).isEmpty());
        }

        @Test
        @DisplayName("sending no price is rejected")
        void noPrice() {
            assertFalse(validate(new UpdateProductPricesRequestDTO(1L, 1L, "01", null, null, null)).isEmpty());
        }

        @Test
        @DisplayName("negative prices are rejected")
        void negative() {
            var violations = validate(new UpdateProductPricesRequestDTO(1L, 1L, "01", null, bd("-1"), bd("-1")));
            assertTrue(violates(violations, "newCostPrice"));
            assertTrue(violates(violations, "newSalePrice"));
        }

        @Test
        @DisplayName("supplier and product code are required")
        void required() {
            var violations = validate(new UpdateProductPricesRequestDTO(null, 1L, " ", null, bd("5"), null));
            assertTrue(violates(violations, "supplierId"));
            assertTrue(violates(violations, "productCode"));
        }
    }

    @Nested
    @DisplayName("UpdateProductRequestDTO")
    class UpdateProduct {

        @Test
        @DisplayName("valid GYE update")
        void validGye() {
            assertTrue(validate(new UpdateProductRequestDTO(null, null, "Bandera", AcquisitionType.GYE_CONSIGNACION, 1L)).isEmpty());
        }

        @Test
        @DisplayName("valid QUITO update with quitoCode")
        void validQuito() {
            assertTrue(validate(new UpdateProductRequestDTO(null, "Q-1", "Bandera", null, 1L)).isEmpty());
        }

        @Test
        @DisplayName("quitoCode with a GYE type is rejected")
        void quitoWithGye() {
            assertFalse(validate(new UpdateProductRequestDTO(null, "Q-1", "Bandera", AcquisitionType.GYE_COMPRADA, 1L)).isEmpty());
        }

        @Test
        @DisplayName("no quitoCode and no type is rejected")
        void noType() {
            assertFalse(validate(new UpdateProductRequestDTO(null, null, "Bandera", null, 1L)).isEmpty());
        }

        @Test
        @DisplayName("QUITO type without quitoCode is rejected")
        void quitoWithoutCode() {
            assertFalse(validate(new UpdateProductRequestDTO(null, null, "Bandera", AcquisitionType.QUITO, 1L)).isEmpty());
        }

        @Test
        @DisplayName("blank name and missing category are rejected")
        void required() {
            var violations = validate(new UpdateProductRequestDTO(null, null, " ", AcquisitionType.GYE_COMPRADA, null));
            assertTrue(violates(violations, "name"));
            assertTrue(violates(violations, "categoryId"));
        }
    }

    @Nested
    @DisplayName("UpdateVariantRequestDTO")
    class UpdateVariant {

        @Test
        @DisplayName("blank variant is rejected")
        void blank() {
            assertTrue(violates(validate(new UpdateVariantRequestDTO("  ")), "variant"));
        }

        @Test
        @DisplayName("variant over 150 characters is rejected")
        void tooLong() {
            assertTrue(violates(validate(new UpdateVariantRequestDTO("x".repeat(151))), "variant"));
        }

        @Test
        @DisplayName("regular variant is valid")
        void valid() {
            assertTrue(validate(new UpdateVariantRequestDTO("Roja")).isEmpty());
        }
    }
}
