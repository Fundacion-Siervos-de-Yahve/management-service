package org.fundacionsiervos.management.obligation.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

/** Consigned units still unsold; {@code since} is the entry of the oldest of them. */
public record ConsignedStockDTO(
        Long productId,
        String supplierCode,
        String supplierName,
        String fullCode,
        String name,
        String variant,
        int quantity,
        BigDecimal value,
        LocalDate since
) {}
