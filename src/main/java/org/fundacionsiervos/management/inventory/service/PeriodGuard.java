package org.fundacionsiervos.management.inventory.service;

import lombok.RequiredArgsConstructor;
import org.fundacionsiervos.management.inventory.entity.InventoryClosing;
import org.fundacionsiervos.management.inventory.exception.ClosedPeriodException;
import org.fundacionsiervos.management.inventory.repository.InventoryClosingRepository;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.util.Optional;

/** Nothing can be dated on or before the last closed day. */
@Component
@RequiredArgsConstructor
public class PeriodGuard {
    private final InventoryClosingRepository closingRepository;

    public Optional<LocalDate> lockedUntil() {
        return closingRepository.findFirstByOrderByClosingDateDesc().map(InventoryClosing::getClosingDate);
    }

    public void assertOpen(LocalDate date) {
        lockedUntil().filter(locked -> !date.isAfter(locked)).ifPresent(locked -> {
            throw new ClosedPeriodException("El inventario está cerrado hasta el " + locked
                    + ". Use una fecha posterior");
        });
    }
}
