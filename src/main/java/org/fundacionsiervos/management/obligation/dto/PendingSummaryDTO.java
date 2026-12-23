package org.fundacionsiervos.management.obligation.dto;

import java.math.BigDecimal;
import java.util.List;

/** What is owed both ways, and which collections need attention. */
public record PendingSummaryDTO(
        BigDecimal toPaySuppliers,
        int supplierDebts,
        BigDecimal toCollect,
        List<ReceivableDTO> overdue,
        List<ReceivableDTO> dueSoon
) {}
