package org.fundacionsiervos.management.inventory.valuation;

import java.math.BigDecimal;
import java.util.List;

/** Outcome of valuing the movements of one product with PEPS (FIFO). */
public record PepsResult(List<MovementCost> movements, List<Lot> remainingLots) {

    /** Units of an entry that are still in stock, with their unit cost. */
    public record Lot(Long movementId, int remainingQuantity, BigDecimal unitCost) {
        public BigDecimal value() {
            return unitCost.multiply(BigDecimal.valueOf(remainingQuantity));
        }
    }

    /** Units taken from one lot by an exit. */
    public record Consumption(Long lotMovementId, int quantity, BigDecimal unitCost) {
        public BigDecimal value() {
            return unitCost.multiply(BigDecimal.valueOf(quantity));
        }
    }

    /**
     * Cost of one movement. For an entry, {@code consumptions} is empty and {@code totalCost} is
     * quantity x unit cost; for an exit it is the sum of what was consumed from each lot.
     */
    public record MovementCost(Long movementId, int quantity, BigDecimal totalCost, List<Consumption> consumptions) {}

    public BigDecimal remainingValue() {
        return remainingLots.stream().map(Lot::value).reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    public int remainingQuantity() {
        return remainingLots.stream().mapToInt(Lot::remainingQuantity).sum();
    }
}
