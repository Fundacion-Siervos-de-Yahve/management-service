package org.fundacionsiervos.management.persistence;

import org.fundacionsiervos.management.category.entity.Category;
import org.fundacionsiervos.management.product.entity.AcquisitionType;
import org.fundacionsiervos.management.product.entity.Product;
import org.fundacionsiervos.management.product.entity.ProductPriceHistory;
import org.fundacionsiervos.management.supplier.entity.Supplier;
import org.fundacionsiervos.management.supplier.entity.SupplierCategory;
import org.fundacionsiervos.management.support.AbstractIntegrationTest;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataIntegrityViolationException;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.*;

class SchemaAndRepositoryIT extends AbstractIntegrationTest {

    @Nested
    @DisplayName("findMaxNumericCode")
    class MaxNumericCode {

        @Test
        @DisplayName("suppliers: null when empty")
        void supplierEmpty() {
            assertNull(supplierRepository.findMaxNumericCode());
        }

        @Test
        @DisplayName("suppliers: numeric (not lexicographic) maximum, ignoring codes that do not match PR + digits")
        void supplierMax() {
            saveSupplier("PR02");
            saveSupplier("PR10");
            saveSupplier("PR9");
            saveSupplier("XX99");

            assertEquals(10, supplierRepository.findMaxNumericCode());
        }

        @Test
        @DisplayName("categories: null when empty")
        void categoryEmpty() {
            assertNull(categoryRepository.findMaxNumericCode());
        }

        @Test
        @DisplayName("categories: numeric (not lexicographic) maximum")
        void categoryMax() {
            saveCategory("02");
            saveCategory("10");
            saveCategory("9");

            assertEquals(10, categoryRepository.findMaxNumericCode());
        }

        @Test
        @DisplayName("products: maximum code is calculated per supplier")
        void productMaxPerSupplier() {
            Category category = saveCategory("01");
            SupplierCategory a = link(saveSupplier("PR01"), category);
            SupplierCategory b = link(saveSupplier("PR02"), category);
            saveProduct(a, "02", null, "S1");
            saveProduct(a, "10", null, "S2");
            saveProduct(b, "03", null, "S3");

            assertEquals(10, productRepository.findMaxNumericCodeBySupplierId(a.getSupplier().getId()));
            assertEquals(3, productRepository.findMaxNumericCodeBySupplierId(b.getSupplier().getId()));
            assertNull(productRepository.findMaxNumericCodeBySupplierId(-1L));
        }
    }

    @Nested
    @DisplayName("unique constraints")
    class UniqueConstraints {

        @Test
        @DisplayName("supplier code is unique")
        void supplierCode() {
            saveSupplier("PR01");

            assertThrows(DataIntegrityViolationException.class, () -> saveSupplier("PR01"));
        }

        @Test
        @DisplayName("category code is unique")
        void categoryCode() {
            saveCategory("01");

            assertThrows(DataIntegrityViolationException.class, () -> saveCategory("01"));
        }

        @Test
        @DisplayName("(supplier, category) association is unique")
        void supplierCategory() {
            Supplier s = saveSupplier("PR01");
            Category c = saveCategory("01");
            link(s, c);

            assertThrows(DataIntegrityViolationException.class, () -> link(s, c));
        }

        @Test
        @DisplayName("sku is unique")
        void sku() {
            SupplierCategory sc = link(saveSupplier("PR01"), saveCategory("01"));
            saveProduct(sc, "01", "Roja", "S1");

            assertThrows(DataIntegrityViolationException.class, () -> saveProduct(sc, "02", null, "S1"));
        }

        @Test
        @DisplayName("same code is allowed for different suppliers")
        void sameCodeDifferentSupplier() {
            Category c = saveCategory("01");
            SupplierCategory a = link(saveSupplier("PR01"), c);
            SupplierCategory b = link(saveSupplier("PR02"), c);
            saveProduct(a, "01", null, "S1");

            assertDoesNotThrow(() -> saveProduct(b, "01", null, "S2"));
        }

        @Test
        @DisplayName("same code is allowed for different variants of the same supplier")
        void sameCodeDifferentVariants() {
            SupplierCategory sc = link(saveSupplier("PR01"), saveCategory("01"));
            saveProduct(sc, "01", "Roja", "S1");

            assertDoesNotThrow(() -> saveProduct(sc, "01", "Azul", "S2"));
        }

        @Test
        @DisplayName("(supplier, code, variant) is unique")
        void variantUnique() {
            SupplierCategory sc = link(saveSupplier("PR01"), saveCategory("01"));
            saveProduct(sc, "01", "Roja", "S1");

            assertThrows(DataIntegrityViolationException.class, () -> saveProduct(sc, "01", "Roja", "S2"));
        }

        @Test
        @DisplayName("(supplier, code, variant) is unique ignoring case")
        void variantUniqueIgnoringCase() {
            SupplierCategory sc = link(saveSupplier("PR01"), saveCategory("01"));
            saveProduct(sc, "01", "Roja", "S1");

            assertThrows(DataIntegrityViolationException.class, () -> saveProduct(sc, "01", "roja", "S2"));
        }

        @Test
        @DisplayName("only one product without variant per (supplier, code)")
        void onlyOneBaseWithoutVariant() {
            SupplierCategory sc = link(saveSupplier("PR01"), saveCategory("01"));
            saveProduct(sc, "01", null, "S1");

            assertThrows(DataIntegrityViolationException.class, () -> saveProduct(sc, "01", null, "S2"));
        }

        @Test
        @DisplayName("a base without variant may coexist with variants of the same code")
        void baseCoexistsWithVariants() {
            SupplierCategory sc = link(saveSupplier("PR01"), saveCategory("01"));
            saveProduct(sc, "01", null, "S1");

            assertDoesNotThrow(() -> saveProduct(sc, "01", "Roja", "S2"));
        }
    }

    @Nested
    @DisplayName("queries and cascade")
    class Queries {

        @Test
        @DisplayName("variant existence check ignores case")
        void variantExistsIgnoreCase() {
            SupplierCategory sc = link(saveSupplier("PR01"), saveCategory("01"));
            saveProduct(sc, "01", "Roja", "S1");
            Long supplierId = sc.getSupplier().getId();

            assertTrue(productRepository.existsBySupplierCategorySupplierIdAndCodeAndVariantIgnoreCase(supplierId, "01", "ROJA"));
            assertFalse(productRepository.existsBySupplierCategorySupplierIdAndCodeAndVariantIgnoreCase(supplierId, "01", "Azul"));
            assertFalse(productRepository.existsBySupplierCategorySupplierIdAndCodeAndVariantIgnoreCase(-1L, "01", "Roja"));
        }

        @Test
        @DisplayName("lookup by supplier and code returns every variant with supplier and category loaded")
        void groupLookup() {
            SupplierCategory sc = link(saveSupplier("PR01"), saveCategory("01"));
            saveProduct(sc, "01", "Roja", "S1");
            saveProduct(sc, "01", "Azul", "S2");
            saveProduct(sc, "02", null, "S3");

            var group = productRepository.findAllBySupplierCategorySupplierIdAndCode(sc.getSupplier().getId(), "01");

            assertEquals(2, group.size());
            assertEquals("PR01", group.getFirst().getSupplierCategory().getSupplier().getCode());
        }

        @Test
        @DisplayName("deleting a product cascades to its price history")
        void deleteCascadesHistory() {
            SupplierCategory sc = link(saveSupplier("PR01"), saveCategory("01"));
            Product product = saveProduct(sc, "01", null, "S1");
            productPriceHistoryRepository.save(ProductPriceHistory.builder()
                    .product(product)
                    .previousPrice(BigDecimal.TEN).newPrice(BigDecimal.TEN)
                    .previousCost(BigDecimal.ONE).newCost(BigDecimal.ONE)
                    .utility(BigDecimal.valueOf(9))
                    .updatedAt(LocalDateTime.now())
                    .build());
            assertEquals(1, productPriceHistoryRepository.count());

            productRepository.delete(product);

            assertEquals(0, productPriceHistoryRepository.count());
        }

        @Test
        @DisplayName("acquisition type is persisted as text")
        void acquisitionTypePersisted() {
            SupplierCategory sc = link(saveSupplier("PR01"), saveCategory("01"));
            saveProduct(sc, "01", null, "S1", AcquisitionType.GYE_CONSIGNACION);

            String stored = jdbc.queryForObject("SELECT acquisition_type FROM products WHERE sku = 'S1'", String.class);

            assertEquals("GYE_CONSIGNACION", stored);
        }
    }
}
