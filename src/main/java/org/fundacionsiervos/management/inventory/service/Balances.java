package org.fundacionsiervos.management.inventory.service;

import org.fundacionsiervos.management.inventory.entity.InventoryMovement;
import org.fundacionsiervos.management.inventory.entity.MovementDirection;
import org.fundacionsiervos.management.inventory.exception.InvalidMovementException;

import java.time.LocalDate;
import java.util.List;

import static org.fundacionsiervos.management.inventory.InventoryConstants.INITIAL_BALANCE;

/** The stock of an article can never be negative, on any date. */
public final class Balances {
    private Balances() {}

    /** @param movements every movement of one article, ordered by date and id */
    public static void assertNeverNegative(List<InventoryMovement> movements, LocalDate from) {
        int balance = INITIAL_BALANCE;
        for (InventoryMovement m : movements) {
            balance += m.getDirection() == MovementDirection.IN ? m.getQuantity() : -m.getQuantity();
            if (balance < INITIAL_BALANCE && !m.getMovementDate().isBefore(from)) {
                throw new InvalidMovementException("Existencias insuficientes: el saldo quedaría en " + balance
                        + " el " + m.getMovementDate());
            }
        }
    }
}
