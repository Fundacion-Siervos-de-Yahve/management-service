package org.fundacionsiervos.management.obligation.dto;

import org.fundacionsiervos.management.sale.entity.SaleType;

import java.math.BigDecimal;
import java.time.LocalDate;

/** A note with money still to collect. */
public record ReceivableDTO(
        Long saleId,
        int saleNumber,
        LocalDate saleDate,
        LocalDate dueDate,
        SaleType type,
        Long customerId,
        String customerName,
        String customerPhone,
        BigDecimal total,
        BigDecimal paid,
        BigDecimal balance,
        boolean overdue
) {}
