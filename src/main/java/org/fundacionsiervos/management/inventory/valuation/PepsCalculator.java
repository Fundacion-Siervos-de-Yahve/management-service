package org.fundacionsiervos.management.inventory.valuation;

import org.fundacionsiervos.management.inventory.entity.InventoryMovement;
import org.fundacionsiervos.management.inventory.entity.MovementDirection;
import org.fundacionsiervos.management.inventory.valuation.PepsResult.Consumption;
import org.fundacionsiervos.management.inventory.valuation.PepsResult.Lot;
import org.fundacionsiervos.management.inventory.valuation.PepsResult.MovementCost;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;

/**
 * Values the movements of a product with PEPS (first in, first out).
 * <p>
 * Nothing is stored: it is recomputed from the movements, so a movement dated in the past
 * automatically changes the consumption of every later one.
 * <p>
 * An entry without unit cost (customer return, adjustment...) takes the last known cost; if there is
 * none yet, the fallback cost given by the caller.
 */
@Component
public class PepsCalculator {

    /** @param movements already ordered by movement date and then id */
    public PepsResult calculate(List<InventoryMovement> movements, BigDecimal fallbackCost) {
        Deque<MutableLot> lots = new ArrayDeque<>();
        List<MovementCost> costs = new ArrayList<>();
        BigDecimal lastKnownCost = fallbackCost;

        for (InventoryMovement movement : movements) {
            if (movement.getDirection() == MovementDirection.IN) {
                BigDecimal cost = movement.getUnitCost() != null ? movement.getUnitCost() : lastKnownCost;
                lastKnownCost = cost;
                lots.addLast(new MutableLot(movement.getId(), movement.getQuantity(), cost));
                costs.add(new MovementCost(movement.getId(), movement.getQuantity(),
                        cost.multiply(BigDecimal.valueOf(movement.getQuantity())), List.of()));
            } else {
                costs.add(consume(movement, lots));
            }
        }

        List<Lot> remaining = lots.stream()
                .map(l -> new Lot(l.movementId, l.remaining, l.unitCost))
                .toList();
        return new PepsResult(costs, remaining);
    }

    private MovementCost consume(InventoryMovement exit, Deque<MutableLot> lots) {
        int pending = exit.getQuantity();
        List<Consumption> consumptions = new ArrayList<>();
        BigDecimal total = BigDecimal.ZERO;

        while (pending > 0) {
            MutableLot lot = lots.peekFirst();
            if (lot == null) {
                throw new IllegalStateException("El egreso " + exit.getId() + " supera las unidades disponibles en los lotes");
            }
            int taken = Math.min(pending, lot.remaining);
            Consumption consumption = new Consumption(lot.movementId, taken, lot.unitCost);
            consumptions.add(consumption);
            total = total.add(consumption.value());
            lot.remaining -= taken;
            pending -= taken;
            if (lot.remaining == 0) {
                lots.removeFirst();
            }
        }
        return new MovementCost(exit.getId(), exit.getQuantity(), total, consumptions);
    }

    private static final class MutableLot {
        private final Long movementId;
        private final BigDecimal unitCost;
        private int remaining;

        private MutableLot(Long movementId, int remaining, BigDecimal unitCost) {
            this.movementId = movementId;
            this.remaining = remaining;
            this.unitCost = unitCost;
        }
    }
}
