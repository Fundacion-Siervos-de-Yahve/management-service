package org.fundacionsiervos.management.persistence;

import org.fundacionsiervos.management.category.entity.Category;
import org.fundacionsiervos.management.product.entity.AcquisitionType;
import org.fundacionsiervos.management.product.entity.Product;
import org.fundacionsiervos.management.product.entity.ProductPriceHistory;
import org.fundacionsiervos.management.supplier.entity.Supplier;
import org.fundacionsiervos.management.support.AbstractIntegrationTest.Link;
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
        @DisplayName("categories: only the seeded Varios category exists")
        void categoryOnlyDefault() {
            // only the seeded "Varios" (03) exists
            assertEquals(3, categoryRepository.findMaxNumericCode());
            assertNull(categoryRepository.findMaxNumericCodeExcluding("03"));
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
        @DisplayName("migration seeds the 'Varios' category with code 03")
        void defaultCategorySeeded() {
            assertEquals("Varios", jdbc.queryForObject("SELECT name FROM categories WHERE code = '03'", String.class));
        }

        @Test
        @DisplayName("products: maximum code is calculated per supplier")
        void productMaxPerSupplier() {
            Category category = saveCategory("01");
            Link a = link(saveSupplier("PR01"), category);
            Link b = link(saveSupplier("PR02"), category);
            saveProduct(a, "02", null);
            saveProduct(a, "10", null);
            saveProduct(b, "03", null);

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
        @DisplayName("same code is allowed for different suppliers")
        void sameCodeDifferentSupplier() {
            Category c = saveCategory("01");
            Link a = link(saveSupplier("PR01"), c);
            Link b = link(saveSupplier("PR02"), c);
            saveProduct(a, "01", null);

            assertDoesNotThrow(() -> saveProduct(b, "01", null));
        }

        @Test
        @DisplayName("same code is allowed for different variants of the same supplier")
        void sameCodeDifferentVariants() {
            Link sc = link(saveSupplier("PR01"), saveCategory("01"));
            saveProduct(sc, "01", "Roja");

            assertDoesNotThrow(() -> saveProduct(sc, "01", "Azul"));
        }

        @Test
        @DisplayName("(supplier, code, variant) is unique")
        void variantUnique() {
            Link sc = link(saveSupplier("PR01"), saveCategory("01"));
            saveProduct(sc, "01", "Roja");

            assertThrows(DataIntegrityViolationException.class, () -> saveProduct(sc, "01", "Roja"));
        }

        @Test
        @DisplayName("(supplier, code, variant) is unique ignoring case")
        void variantUniqueIgnoringCase() {
            Link sc = link(saveSupplier("PR01"), saveCategory("01"));
            saveProduct(sc, "01", "Roja");

            assertThrows(DataIntegrityViolationException.class, () -> saveProduct(sc, "01", "roja"));
        }

        @Test
        @DisplayName("only one product without variant per (supplier, code)")
        void onlyOneBaseWithoutVariant() {
            Link sc = link(saveSupplier("PR01"), saveCategory("01"));
            saveProduct(sc, "01", null);

            assertThrows(DataIntegrityViolationException.class, () -> saveProduct(sc, "01", null));
        }

        @Test
        @DisplayName("a base without variant may coexist with variants of the same code")
        void baseCoexistsWithVariants() {
            Link sc = link(saveSupplier("PR01"), saveCategory("01"));
            saveProduct(sc, "01", null);

            assertDoesNotThrow(() -> saveProduct(sc, "01", "Roja"));
        }
    }

    @Nested
    @DisplayName("queries and cascade")
    class Queries {

        @Test
        @DisplayName("variant existence check ignores case")
        void variantExistsIgnoreCase() {
            Link sc = link(saveSupplier("PR01"), saveCategory("01"));
            saveProduct(sc, "01", "Roja");
            Long supplierId = sc.getSupplier().getId();

            assertTrue(productRepository.existsBySupplierIdAndCodeAndVariantIgnoreCase(supplierId, "01", "ROJA"));
            assertFalse(productRepository.existsBySupplierIdAndCodeAndVariantIgnoreCase(supplierId, "01", "Azul"));
            assertFalse(productRepository.existsBySupplierIdAndCodeAndVariantIgnoreCase(-1L, "01", "Roja"));
        }

        @Test
        @DisplayName("lookup by supplier and code returns every variant with supplier and category loaded")
        void groupLookup() {
            Link sc = link(saveSupplier("PR01"), saveCategory("01"));
            saveProduct(sc, "01", "Roja");
            saveProduct(sc, "01", "Azul");
            saveProduct(sc, "02", null);

            var group = productRepository.findAllBySupplierIdAndCode(sc.getSupplier().getId(), "01");

            assertEquals(2, group.size());
            assertEquals("PR01", group.getFirst().getSupplier().getCode());
        }

        @Test
        @DisplayName("deleting a product cascades to its price history")
        void deleteCascadesHistory() {
            Link sc = link(saveSupplier("PR01"), saveCategory("01"));
            Product product = saveProduct(sc, "01", null);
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
            Link sc = link(saveSupplier("PR01"), saveCategory("01"));
            saveProduct(sc, "01", null, AcquisitionType.GYE_CONSIGNACION);

            String stored = jdbc.queryForObject("SELECT acquisition_type FROM products LIMIT 1", String.class);

            assertEquals("GYE_CONSIGNACION", stored);
        }
    }
}
