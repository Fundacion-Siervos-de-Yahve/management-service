package org.fundacionsiervos.management.report.dto;

import org.fundacionsiervos.management.product.entity.AcquisitionType;

import java.math.BigDecimal;
import java.time.LocalDate;

/** One article sold, net of returns. */
public record SoldLineDTO(
        Long lineId,
        Long saleId,
        int saleNumber,
        LocalDate date,
        Long customerId,
        int customerCode,
        String customerName,
        String fullCode,
        String name,
        String variant,
        AcquisitionType acquisitionType,
        int quantity,
        BigDecimal unitCost,
        BigDecimal unitPrice,
        BigDecimal totalCost,
        BigDecimal totalSale,
        BigDecimal utility
) {}
