package org.fundacionsiervos.management.product.dto;

import org.fundacionsiervos.management.product.entity.AcquisitionType;
import org.fundacionsiervos.management.product.entity.Product;

import java.math.BigDecimal;

public record ProductResponseDTO(
        Long id,
        String sku,
        String code,
        String quitoCode,
        String name,
        String variant,
        BigDecimal currentCostPrice,
        BigDecimal currentSalePrice,
        BigDecimal utility,
        AcquisitionType acquisitionType,
        SupplierSummary supplier,
        CategorySummary category
) {
    public record SupplierSummary(Long id, String code, String name) {}
    public record CategorySummary(Long id, String code, String name) {}

    public static ProductResponseDTO from(Product product) {
        var sc = product.getSupplierCategory();
        var supplier = sc != null ? sc.getSupplier() : null;
        var category = sc != null ? sc.getCategory() : null;

        return new ProductResponseDTO(
                product.getId(),
                product.getSku(),
                product.getCode(),
                product.getQuitoCode(),
                product.getName(),
                product.getVariant(),
                product.getCurrentCostPrice(),
                product.getCurrentSalePrice(),
                product.getUtility(),
                product.getAcquisitionType(),
                supplier == null ? null : new SupplierSummary(supplier.getId(), supplier.getCode(), supplier.getName()),
                category == null ? null : new CategorySummary(category.getId(), category.getCode(), category.getName())
        );
    }
}
