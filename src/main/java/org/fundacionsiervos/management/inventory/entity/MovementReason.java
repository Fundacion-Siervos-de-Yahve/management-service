package org.fundacionsiervos.management.inventory.entity;

import java.util.EnumSet;
import java.util.Set;

import static org.fundacionsiervos.management.inventory.entity.MovementDirection.IN;
import static org.fundacionsiervos.management.inventory.entity.MovementDirection.OUT;

public enum MovementReason {
    // Entries
    PURCHASE(IN),
    QUITO_TRANSFER(IN),
    CONSIGNMENT(IN),
    CUSTOMER_RETURN(IN),
    REPAIRED(IN),
    INITIAL_BALANCE(IN),
    // Stock out
    SUPPLIER_RETURN(OUT),
    REPAIR(OUT),
    // Both directions
    DONATION(IN, OUT),
    ADJUSTMENT(IN, OUT);
    // SALE is reserved for the sales epic.

    private final Set<MovementDirection> directions;

    MovementReason(MovementDirection first, MovementDirection... rest) {
        this.directions = EnumSet.of(first, rest);
    }

    public boolean allows(MovementDirection direction) {
        return directions.contains(direction);
    }
}
