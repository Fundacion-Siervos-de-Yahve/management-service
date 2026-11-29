package org.fundacionsiervos.management.support;

import org.fundacionsiervos.management.category.entity.Category;
import org.fundacionsiervos.management.category.repository.CategoryRepository;
import org.fundacionsiervos.management.product.entity.AcquisitionType;
import org.fundacionsiervos.management.product.entity.Product;
import org.fundacionsiervos.management.product.repository.ProductPriceHistoryRepository;
import org.fundacionsiervos.management.product.repository.ProductRepository;
import org.fundacionsiervos.management.supplier.entity.Supplier;
import org.fundacionsiervos.management.supplier.entity.SupplierCategory;
import org.fundacionsiervos.management.supplier.repository.SupplierCategoryRepository;
import org.fundacionsiervos.management.supplier.repository.SupplierRepository;
import org.junit.jupiter.api.AfterEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.testcontainers.mysql.MySQLContainer;

import java.math.BigDecimal;

/**
 * Base for integration tests: one shared MySQL 8.4 container for the whole suite,
 * with Flyway migrations applied. Requires Docker.
 * Every test leaves the database empty (see {@link #cleanDatabase()}).
 */
@SpringBootTest
@AutoConfigureMockMvc
public abstract class AbstractIntegrationTest {

    @ServiceConnection
    static final MySQLContainer MYSQL = new MySQLContainer("mysql:8.4");

    static {
        MYSQL.start();
    }

    @Autowired
    protected MockMvc mockMvc;
    @Autowired
    protected JdbcTemplate jdbc;
    @Autowired
    protected SupplierRepository supplierRepository;
    @Autowired
    protected CategoryRepository categoryRepository;
    @Autowired
    protected SupplierCategoryRepository supplierCategoryRepository;
    @Autowired
    protected ProductRepository productRepository;
    @Autowired
    protected ProductPriceHistoryRepository productPriceHistoryRepository;

    @AfterEach
    void cleanDatabase() {
        jdbc.execute("DELETE FROM product_price_history");
        jdbc.execute("DELETE FROM products");
        jdbc.execute("DELETE FROM supplier_categories");
        jdbc.execute("DELETE FROM suppliers");
        jdbc.execute("DELETE FROM categories");
    }

    protected Supplier saveSupplier(String code) {
        return supplierRepository.save(new Supplier(code, "Supplier " + code));
    }

    protected Category saveCategory(String code) {
        return categoryRepository.save(new Category(code, "Category " + code));
    }

    protected SupplierCategory link(Supplier supplier, Category category) {
        return supplierCategoryRepository.save(new SupplierCategory(supplier, category));
    }

    protected Product saveProduct(SupplierCategory sc, String code, String variant, String sku) {
        return saveProduct(sc, code, variant, sku, AcquisitionType.GYE_COMPRADA);
    }

    protected Product saveProduct(SupplierCategory sc, String code, String variant, String sku, AcquisitionType type) {
        return productRepository.save(Product.builder()
                .code(code)
                .quitoCode(type == AcquisitionType.QUITO ? "Q-100" : null)
                .sku(sku)
                .name("Bandera")
                .variant(variant)
                .currentSalePrice(new BigDecimal("15.00"))
                .currentCostPrice(new BigDecimal("10.00"))
                .utility(new BigDecimal("5.00"))
                .acquisitionType(type)
                .supplierCategory(sc)
                .build());
    }
}
