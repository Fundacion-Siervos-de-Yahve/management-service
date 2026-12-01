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

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.*;

class SchemaAndRepositoryIT extends AbstractIntegrationTest {

    @Nested
    @DisplayName("codes already in use")
    class CodesInUse {

        @Test
        @DisplayName("suppliers: every code is returned, including those outside PR + digits")
        void supplierCodes() {
            saveSupplier("PR02");
            saveSupplier("PR10");
            saveSupplier("XX99");

            assertThat(supplierRepository.findAllCodes()).containsExactlyInAnyOrder("PR01", "PR02", "PR10", "XX99");
        }

        @Test
        @DisplayName("categories: the seeded Varios category (03) is already in use")
        void categoryCodes() {
            saveCategory("02");
            saveCategory("10");

            assertThat(categoryRepository.findAllCodes()).containsExactlyInAnyOrder("02", "03", "10");
        }

        @Test
        @DisplayName("migration seeds the fixed Quito supplier PR01 'CNC-Quito'")
        void quitoSupplierSeeded() {
            assertEquals("CNC-Quito", jdbc.queryForObject("SELECT name FROM suppliers WHERE code = 'PR01'", String.class));
        }

        @Test
        @DisplayName("migration seeds the 'Varios' category with code 03")
        void defaultCategorySeeded() {
            assertEquals("Varios", jdbc.queryForObject("SELECT name FROM categories WHERE code = '03'", String.class));
        }

        @Test
        @DisplayName("products: used numbers are listed per supplier and category")
        void productCodesPerSupplierAndCategory() {
            Category cat1 = saveCategory("01");
            Category cat2 = saveCategory("02");
            var s1 = saveSupplier("PR21");
            var s2 = saveSupplier("PR02");
            saveProduct(link(s1, cat1), "02", null);
            saveProduct(link(s1, cat1), "10", null);
            saveProduct(link(s1, cat2), "01", null);
            saveProduct(link(s2, cat1), "03", null);

            assertThat(productRepository.findCodesBySupplierIdAndCategoryId(s1.getId(), cat1.getId()))
                    .containsExactlyInAnyOrder("02", "10");
            assertThat(productRepository.findCodesBySupplierIdAndCategoryId(s1.getId(), cat2.getId()))
                    .containsExactly("01");
            assertThat(productRepository.findCodesBySupplierIdAndCategoryId(s2.getId(), cat2.getId())).isEmpty();
        }
    }

    @Nested
    @DisplayName("unique constraints")
    class UniqueConstraints {

        @Test
        @DisplayName("supplier code is unique")
        void supplierCode() {
            saveSupplier("PR21");

            assertThrows(DataIntegrityViolationException.class, () -> saveSupplier("PR21"));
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
            Link a = link(saveSupplier("PR21"), c);
            Link b = link(saveSupplier("PR02"), c);
            saveProduct(a, "01", null);

            assertDoesNotThrow(() -> saveProduct(b, "01", null));
        }

        @Test
        @DisplayName("same code is allowed for different variants of the same supplier")
        void sameCodeDifferentVariants() {
            Link sc = link(saveSupplier("PR21"), saveCategory("01"));
            saveProduct(sc, "01", "Roja");

            assertDoesNotThrow(() -> saveProduct(sc, "01", "Azul"));
        }

        @Test
        @DisplayName("(supplier, code, variant) is unique")
        void variantUnique() {
            Link sc = link(saveSupplier("PR21"), saveCategory("01"));
            saveProduct(sc, "01", "Roja");

            assertThrows(DataIntegrityViolationException.class, () -> saveProduct(sc, "01", "Roja"));
        }

        @Test
        @DisplayName("(supplier, category, code, variant) is unique ignoring case")
        void variantUniqueIgnoringCase() {
            Link sc = link(saveSupplier("PR21"), saveCategory("01"));
            saveProduct(sc, "01", "Roja");

            assertThrows(DataIntegrityViolationException.class, () -> saveProduct(sc, "01", "roja"));
        }

        @Test
        @DisplayName("only one product without variant per (supplier, category, code)")
        void onlyOneBaseWithoutVariant() {
            Link sc = link(saveSupplier("PR21"), saveCategory("01"));
            saveProduct(sc, "01", null);

            assertThrows(DataIntegrityViolationException.class, () -> saveProduct(sc, "01", null));
        }

        @Test
        @DisplayName("a base without variant may coexist with variants of the same code")
        void baseCoexistsWithVariants() {
            Link sc = link(saveSupplier("PR21"), saveCategory("01"));
            saveProduct(sc, "01", null);

            assertDoesNotThrow(() -> saveProduct(sc, "01", "Roja"));
        }
    }

    @Test
    @DisplayName("the same article number can be used in different categories of one supplier, but not twice in one")
    void sameNumberInDifferentCategories() {
        var supplier = saveSupplier("PR21");
        Link cat1 = link(supplier, saveCategory("01"));
        Link cat2 = link(supplier, saveCategory("02"));
        saveProduct(cat1, "01", null);

        assertDoesNotThrow(() -> saveProduct(cat2, "01", null));
        assertThrows(DataIntegrityViolationException.class, () -> saveProduct(cat1, "01", null));
    }

    @Nested
    @DisplayName("queries and cascade")
    class Queries {

        @Test
        @DisplayName("variant existence check ignores case")
        void variantExistsIgnoreCase() {
            Link sc = link(saveSupplier("PR21"), saveCategory("01"));
            saveProduct(sc, "01", "Roja");
            Long supplierId = sc.getSupplier().getId();

            Long categoryId = sc.getCategory().getId();

            assertTrue(productRepository.existsBySupplierIdAndCategoryIdAndCodeAndVariantIgnoreCase(supplierId, categoryId, "01", "ROJA"));
            assertFalse(productRepository.existsBySupplierIdAndCategoryIdAndCodeAndVariantIgnoreCase(supplierId, categoryId, "01", "Azul"));
            assertFalse(productRepository.existsBySupplierIdAndCategoryIdAndCodeAndVariantIgnoreCase(-1L, categoryId, "01", "Roja"));
        }

        @Test
        @DisplayName("lookup by supplier, category and code returns every variant with supplier and category loaded")
        void groupLookup() {
            Link sc = link(saveSupplier("PR21"), saveCategory("01"));
            saveProduct(sc, "01", "Roja");
            saveProduct(sc, "01", "Azul");
            saveProduct(sc, "02", null);

            var group = productRepository.findAllBySupplierIdAndCategoryIdAndCode(sc.getSupplier().getId(), sc.getCategory().getId(), "01");

            assertEquals(2, group.size());
            assertEquals("PR21", group.getFirst().getSupplier().getCode());
        }

        @Test
        @DisplayName("deleting a product cascades to its price history")
        void deleteCascadesHistory() {
            Link sc = link(saveSupplier("PR21"), saveCategory("01"));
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
            Link sc = link(saveSupplier("PR21"), saveCategory("01"));
            saveProduct(sc, "01", null, AcquisitionType.GYE_CONSIGNACION);

            String stored = jdbc.queryForObject("SELECT acquisition_type FROM products LIMIT 1", String.class);

            assertEquals("GYE_CONSIGNACION", stored);
        }
    }
}
