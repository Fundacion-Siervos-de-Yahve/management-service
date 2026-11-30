package org.fundacionsiervos.management.inventory.dto;

import org.fundacionsiervos.management.product.entity.AcquisitionType;

import java.util.Map;

public record ProductStockResponseDTO(
        Long productId,
        String code,
        String fullCode,
        Long categoryId,
        String categoryCode,
        String name,
        String variant,
        Long supplierId,
        String supplierCode,
        AcquisitionType acquisitionType,
        int quantity,
        Map<AcquisitionType, Integer> byAcquisitionType,
        boolean hasMovements
) {}
