package org.fundacionsiervos.management.obligation.service;

import lombok.RequiredArgsConstructor;
import org.fundacionsiervos.management.obligation.dto.PendingSummaryDTO;
import org.fundacionsiervos.management.obligation.dto.ReceivableDTO;
import org.fundacionsiervos.management.obligation.dto.SupplierDebtDTO;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.util.List;

@Service
@RequiredArgsConstructor
public class PendingSummaryService {
    /** A collection is "due soon" this many days before its deadline. */
    static final int DUE_SOON_DAYS = 7;

    private final SupplierDebtService supplierDebtService;
    private final ReceivableService receivableService;
    private final Clock clock;

    @Transactional(readOnly = true)
    public PendingSummaryDTO summary() {
        List<SupplierDebtDTO> debts = supplierDebtService.findAll(false);
        List<ReceivableDTO> receivables = receivableService.findAll();
        LocalDate limit = LocalDate.now(clock).plusDays(DUE_SOON_DAYS);
        return new PendingSummaryDTO(
                debts.stream().map(SupplierDebtDTO::amount).reduce(BigDecimal.ZERO, BigDecimal::add),
                debts.size(),
                receivables.stream().map(ReceivableDTO::balance).reduce(BigDecimal.ZERO, BigDecimal::add),
                receivables.stream().filter(ReceivableDTO::overdue).toList(),
                receivables.stream()
                        .filter(r -> !r.overdue() && r.dueDate() != null && !r.dueDate().isAfter(limit))
                        .toList());
    }
}
