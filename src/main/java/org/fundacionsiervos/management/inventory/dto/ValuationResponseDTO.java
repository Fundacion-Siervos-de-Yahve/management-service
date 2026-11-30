package org.fundacionsiervos.management.inventory.dto;

import org.fundacionsiervos.management.product.entity.AcquisitionType;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

/** PEPS valuation of the inventory at a cut-off date, grouped by supplier. */
public record ValuationResponseDTO(
        LocalDate asOf,
        long totalQuantity,
        BigDecimal totalValue,
        Map<AcquisitionType, ModalityTotal> byAcquisitionType,
        List<SupplierValuation> suppliers
) {
    public record ModalityTotal(long quantity, BigDecimal value) {}

    public record SupplierValuation(
            Long supplierId,
            String supplierCode,
            String supplierName,
            long totalQuantity,
            BigDecimal totalValue,
            List<ProductValuation> products
    ) {}

    /** One row per product and modality (lots of different modalities are valued separately). */
    public record ProductValuation(
            Long productId,
            String code,
            String fullCode,
            String categoryCode,
            String name,
            String variant,
            AcquisitionType acquisitionType,
            long quantity,
            BigDecimal value
    ) {}
}
