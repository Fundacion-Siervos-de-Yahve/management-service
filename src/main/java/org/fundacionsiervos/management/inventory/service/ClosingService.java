package org.fundacionsiervos.management.inventory.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.fundacionsiervos.management.inventory.dto.*;
import org.fundacionsiervos.management.inventory.entity.InventoryClosing;
import org.fundacionsiervos.management.inventory.entity.InventoryClosingLine;
import org.fundacionsiervos.management.inventory.exception.ClosedPeriodException;
import org.fundacionsiervos.management.inventory.exception.ClosingNotFoundException;
import org.fundacionsiervos.management.inventory.repository.InventoryClosingRepository;
import org.fundacionsiervos.management.inventory.repository.InventoryMovementRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class ClosingService {
    private final InventoryClosingRepository closingRepository;
    private final InventoryMovementRepository movementRepository;
    private final InventoryValuationService valuationService;
    private final PeriodGuard periodGuard;
    private final Clock clock;

    @Transactional(readOnly = true)
    public List<ClosingSummaryDTO> findAll() {
        return closingRepository.findAllByOrderByClosingDateDesc().stream().map(ClosingSummaryDTO::from).toList();
    }

    @Transactional(readOnly = true)
    public ClosingDetailDTO findById(Long id) {
        return closingRepository.findById(id).map(ClosingDetailDTO::from)
                .orElseThrow(() -> new ClosingNotFoundException(id));
    }

    /** A month can be closed from its last day on, as long as no later (or the same) month is closed. */
    @Transactional(readOnly = true)
    public ClosingStatusDTO status() {
        LocalDate lockedUntil = periodGuard.lockedUntil().orElse(null);
        List<String> closable = new ArrayList<>();
        YearMonth month = firstOpenMonth(lockedUntil);
        while (month != null && !month.atEndOfMonth().isAfter(today())) {
            closable.add(month.toString());
            month = month.plusMonths(1);
        }
        return new ClosingStatusDTO(lockedUntil, closable);
    }

    @Transactional
    public ClosingSummaryDTO close(String period) {
        YearMonth month = YearMonth.parse(period);
        if (month.atEndOfMonth().isAfter(today())) {
            throw new ClosedPeriodException("El mes " + period + " se puede cerrar desde su último día");
        }
        if (periodGuard.lockedUntil().filter(locked -> !month.atEndOfMonth().isAfter(locked)).isPresent()) {
            throw new ClosedPeriodException("El mes " + period + " ya está cerrado");
        }
        return ClosingSummaryDTO.from(snapshot(month, false));
    }

    /**
     * Closes every month that already ended and was not closed by hand. It starts at the month in which the
     * first movement was recorded (not dated), so that loading past data does not lock it while being typed.
     */
    @Transactional
    public int closeEndedMonths() {
        YearMonth month = firstOpenMonth(periodGuard.lockedUntil().orElse(null));
        int closed = 0;
        while (month != null && month.atEndOfMonth().isBefore(today())) {
            snapshot(month, true);
            closed++;
            month = month.plusMonths(1);
        }
        return closed;
    }

    private YearMonth firstOpenMonth(LocalDate lockedUntil) {
        if (lockedUntil != null) {
            return YearMonth.from(lockedUntil).plusMonths(1);
        }
        LocalDateTime firstRecorded = movementRepository.findFirstRecordedAt();
        return firstRecorded == null ? null : YearMonth.from(firstRecorded);
    }

    private InventoryClosing snapshot(YearMonth month, boolean automatic) {
        LocalDate end = month.atEndOfMonth();
        ValuationResponseDTO valuation = valuationService.valuate(end, null, null);
        InventoryClosing closing = new InventoryClosing(month.toString(), end, LocalDateTime.now(clock), automatic,
                valuation.totalQuantity(), valuation.totalValue());
        valuation.suppliers().forEach(supplier -> supplier.products().forEach(p -> closing.addLine(
                InventoryClosingLine.builder()
                        .productId(p.productId())
                        .supplierCode(supplier.supplierCode())
                        .supplierName(supplier.supplierName())
                        .fullCode(p.fullCode())
                        .name(p.name())
                        .variant(p.variant())
                        .acquisitionType(p.acquisitionType())
                        .quantity(p.quantity())
                        .value(p.value())
                        .build())));
        InventoryClosing saved = closingRepository.save(closing);
        log.info("Inventory closed: period={}, automatic={}, quantity={}, value={}",
                saved.getPeriod(), automatic, saved.getTotalQuantity(), saved.getTotalValue());
        return saved;
    }

    private LocalDate today() {
        return LocalDate.now(clock);
    }
}
