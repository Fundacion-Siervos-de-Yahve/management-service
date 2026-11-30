package org.fundacionsiervos.management.inventory.dto;

import org.fundacionsiervos.management.product.entity.AcquisitionType;

import java.time.LocalDate;
import java.util.List;

/** Stock at a cut-off date, grouped by supplier. */
public record StockAsOfResponseDTO(
        LocalDate asOf,
        List<SupplierStock> suppliers
) {
    public record SupplierStock(
            Long supplierId,
            String supplierCode,
            String supplierName,
            long totalQuantity,
            List<ProductStock> products
    ) {}

    public record ProductStock(
            Long productId,
            String code,
            String fullCode,
            String categoryCode,
            String name,
            String variant,
            AcquisitionType acquisitionType,
            long quantity
    ) {}
}
