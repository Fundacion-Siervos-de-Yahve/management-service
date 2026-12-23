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
import java.util.Map;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class PendingSummaryService {
    /** A collection is "due soon" this many days before its deadline. */
    static final int DUE_SOON_DAYS = 7;

    private final SupplierDebtService supplierDebtService;
    private final ReceivableService receivableService;
    private final Clock clock;

    /** Credit with a supplier only lowers what is owed to that same supplier. */
    private BigDecimal netToPay(List<SupplierDebtDTO> debts) {
        Map<Long, BigDecimal> due = debts.stream().collect(Collectors.groupingBy(SupplierDebtDTO::supplierId,
                Collectors.reducing(BigDecimal.ZERO, SupplierDebtDTO::amount, BigDecimal::add)));
        supplierDebtService.credits().forEach(credit -> due.computeIfPresent(credit.supplierId(),
                (id, amount) -> amount.subtract(credit.amount()).max(BigDecimal.ZERO)));
        return due.values().stream().reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    @Transactional(readOnly = true)
    public PendingSummaryDTO summary() {
        List<SupplierDebtDTO> debts = supplierDebtService.findAll(false);
        List<ReceivableDTO> receivables = receivableService.findAll();
        LocalDate limit = LocalDate.now(clock).plusDays(DUE_SOON_DAYS);
        return new PendingSummaryDTO(
                netToPay(debts),
                debts.size(),
                receivables.stream().map(ReceivableDTO::balance).reduce(BigDecimal.ZERO, BigDecimal::add),
                receivables.stream().filter(ReceivableDTO::overdue).toList(),
                receivables.stream()
                        .filter(r -> !r.overdue() && r.dueDate() != null && !r.dueDate().isAfter(limit))
                        .toList());
    }
}
