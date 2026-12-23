package org.fundacionsiervos.management.obligation.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

/** Money owed to a supplier for consigned units that were sold. */
public record SupplierDebtDTO(
        Long lineId,
        Long supplierId,
        String supplierCode,
        String supplierName,
        Long saleId,
        int saleNumber,
        LocalDate deliveredAt,
        String fullCode,
        String name,
        String variant,
        int quantity,
        BigDecimal amount,
        LocalDate paidDate,
        String paidBy
) {}
