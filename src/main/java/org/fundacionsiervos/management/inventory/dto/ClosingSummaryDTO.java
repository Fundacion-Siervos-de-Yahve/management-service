package org.fundacionsiervos.management.inventory.dto;

import org.fundacionsiervos.management.inventory.entity.InventoryClosing;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

public record ClosingSummaryDTO(
        Long id,
        String period,
        LocalDate closingDate,
        LocalDateTime closedAt,
        boolean automatic,
        long totalQuantity,
        BigDecimal totalValue,
        String createdBy
) {
    public static ClosingSummaryDTO from(InventoryClosing c) {
        return new ClosingSummaryDTO(c.getId(), c.getPeriod(), c.getClosingDate(), c.getClosedAt(),
                c.isAutomatic(), c.getTotalQuantity(), c.getTotalValue(), c.getCreatedBy());
    }
}
