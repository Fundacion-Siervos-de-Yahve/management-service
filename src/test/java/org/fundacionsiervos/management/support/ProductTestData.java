package org.fundacionsiervos.management.support;

import org.fundacionsiervos.management.category.entity.Category;
import org.fundacionsiervos.management.product.entity.AcquisitionType;
import org.fundacionsiervos.management.product.entity.Product;
import org.fundacionsiervos.management.supplier.entity.Supplier;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;

/** In-memory builders for unit tests (no persistence). */
public final class ProductTestData {

    private ProductTestData() {}

    public static Supplier supplier(Long id, String code) {
        Supplier supplier = new Supplier(code, "Supplier " + code);
        ReflectionTestUtils.setField(supplier, "id", id);
        return supplier;
    }

    public static Category category(Long id, String code) {
        Category category = new Category(code, "Category " + code);
        ReflectionTestUtils.setField(category, "id", id);
        return category;
    }

    public static Product product(Long id, String code, String variant,
                                  String sale, String cost, AcquisitionType type, Supplier supplier, Category category) {
        BigDecimal salePrice = new BigDecimal(sale);
        BigDecimal costPrice = new BigDecimal(cost);
        return Product.builder()
                .id(id)
                .code(code)
                .name("Bandera")
                .variant(variant)
                .currentSalePrice(salePrice)
                .currentCostPrice(costPrice)
                .utility(salePrice.subtract(costPrice))
                .acquisitionType(type)
                .quitoCode(type == AcquisitionType.QUITO ? "Q-100" : null)
                .supplier(supplier)
                .category(category)
                .build();
    }
}
