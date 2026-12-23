package org.fundacionsiervos.management.product.dto;

import org.fundacionsiervos.management.common.code.ProductCodes;
import org.fundacionsiervos.management.product.entity.AcquisitionType;
import org.fundacionsiervos.management.product.entity.Product;

import java.math.BigDecimal;

public record ProductResponseDTO(
        Long id,
        String code,
        /** Supplier number (without "PR") + category code + article number; the UI shows it with "PR" in front. */
        String fullCode,
        String quitoCode,
        String name,
        String variant,
        BigDecimal currentCostPrice,
        BigDecimal currentSalePrice,
        BigDecimal utility,
        AcquisitionType acquisitionType,
        SupplierSummary supplier,
        CategorySummary category,
        String warning,
        String createdBy,
        String updatedBy
) {
    public record SupplierSummary(Long id, String code, String name) {}
    public record CategorySummary(Long id, String code, String name) {}

    public static ProductResponseDTO from(Product product) {
        return from(product, null);
    }

    public static ProductResponseDTO from(Product product, String warning) {
        var supplier = product.getSupplier();
        var category = product.getCategory();

        return new ProductResponseDTO(
                product.getId(),
                product.getCode(),
                ProductCodes.fullCode(supplier.getCode(), category.getCode(), product.getCode()),
                product.getQuitoCode(),
                product.getName(),
                product.getVariant(),
                product.getCurrentCostPrice(),
                product.getCurrentSalePrice(),
                product.getUtility(),
                product.getAcquisitionType(),
                new SupplierSummary(supplier.getId(), supplier.getCode(), supplier.getName()),
                new CategorySummary(category.getId(), category.getCode(), category.getName()),
                warning,
                product.getCreatedBy(),
                product.getUpdatedBy()
        );
    }
}
