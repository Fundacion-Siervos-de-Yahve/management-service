package org.fundacionsiervos.management.support;

import static org.fundacionsiervos.management.common.GlobalConstants.QUITO_SUPPLIER_CODE;

import org.fundacionsiervos.management.category.entity.Category;
import org.fundacionsiervos.management.category.repository.CategoryRepository;
import org.fundacionsiervos.management.product.entity.AcquisitionType;
import org.fundacionsiervos.management.product.entity.Product;
import org.fundacionsiervos.management.product.repository.ProductPriceHistoryRepository;
import org.fundacionsiervos.management.product.repository.ProductRepository;
import org.fundacionsiervos.management.supplier.entity.Supplier;
import org.fundacionsiervos.management.supplier.repository.SupplierRepository;
import org.junit.jupiter.api.AfterEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;
import org.testcontainers.mysql.MySQLContainer;

import java.math.BigDecimal;

/**
 * Base for integration tests: one shared MySQL 8.4 container for the whole suite,
 * with Flyway migrations applied. Requires Docker.
 * Every test leaves the database empty (see {@link #cleanDatabase()}).
 */
@SpringBootTest(properties = {"app.inventory.auto-close=false", "app.receipts.dir=build/test-receipts"})
@AutoConfigureMockMvc
@WithMockUser(username = AbstractIntegrationTest.TEST_USERNAME)
public abstract class AbstractIntegrationTest {

    @ServiceConnection
    static final MySQLContainer MYSQL = new MySQLContainer("mysql:8.4");

    static {
        MYSQL.start();
    }

    public static final String TEST_USERNAME = "tester";

    /** An id that no test fixture ever creates. */
    protected static final long UNKNOWN_ID = 999_999L;

    @Autowired
    protected MockMvc mockMvc;
    @Autowired
    protected JdbcTemplate jdbc;
    @Autowired
    protected SupplierRepository supplierRepository;
    @Autowired
    protected CategoryRepository categoryRepository;
    @Autowired
    protected ProductRepository productRepository;
    @Autowired
    protected ProductPriceHistoryRepository productPriceHistoryRepository;

    @AfterEach
    void cleanDatabase() {
        jdbc.execute("DELETE FROM app_users");
        jdbc.execute("DELETE FROM change_log");
        jdbc.execute("DELETE FROM supplier_credit_uses");
        jdbc.execute("DELETE FROM inventory_closings");
        jdbc.execute("DELETE FROM proformas");
        jdbc.execute("DELETE FROM sales");
        jdbc.execute("DELETE FROM document_sequences");
        jdbc.execute("DELETE FROM customers");
        jdbc.execute("UPDATE inventory_movements SET related_movement_id = NULL");
        jdbc.execute("DELETE FROM inventory_movements");
        jdbc.execute("DELETE FROM product_price_history");
        jdbc.execute("DELETE FROM products");
        jdbc.execute("DELETE FROM suppliers WHERE code <> '" + QUITO_SUPPLIER_CODE + "'"); // PR01 = Quito, seeded by migration
        jdbc.execute("DELETE FROM categories WHERE code <> '03'"); // 03 = "Varios", seeded by migration
    }

    /** The fixed Quito supplier (PR01), seeded by migration. */
    protected Supplier quitoSupplier() {
        return supplierRepository.findAll().stream()
                .filter(s -> QUITO_SUPPLIER_CODE.equals(s.getCode())).findFirst().orElseThrow();
    }

    protected Supplier saveSupplier(String code) {
        return supplierRepository.save(new Supplier(code, "Supplier " + code));
    }

    protected Category saveCategory(String code) {
        return categoryRepository.save(new Category(code, "Category " + code));
    }

    /** Supplier + category pair used as the owner of test products. */
    public record Link(Supplier supplier, Category category) {
        public Supplier getSupplier() { return supplier; }
        public Category getCategory() { return category; }
    }

    protected Link link(Supplier supplier, Category category) {
        return new Link(supplier, category);
    }

    protected Product saveProduct(Link sc, String code, String variant) {
        return saveProduct(sc, code, variant, AcquisitionType.GYE_COMPRADA);
    }

    protected Product saveProduct(Link sc, String code, String variant, AcquisitionType type) {
        return productRepository.save(Product.builder()
                .code(code)
                .quitoCode(type == AcquisitionType.QUITO ? "Q-100" : null)
                .name("Bandera")
                .variant(variant)
                .currentSalePrice(new BigDecimal("15.00"))
                .currentCostPrice(new BigDecimal("10.00"))
                .utility(new BigDecimal("5.00"))
                .acquisitionType(type)
                .supplier(sc.supplier())
                .category(sc.category())
                .build());
    }
}
