package org.fundacionsiervos.management.inventory;

import org.fundacionsiervos.management.inventory.entity.InventoryMovement;
import org.fundacionsiervos.management.inventory.entity.MovementDirection;
import org.fundacionsiervos.management.inventory.entity.MovementReason;
import org.fundacionsiervos.management.inventory.valuation.PepsCalculator;
import org.fundacionsiervos.management.inventory.valuation.PepsResult;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class PepsCalculatorTest {
    private static final BigDecimal FALLBACK_COST = new BigDecimal("1.00");
    private static final LocalDate DAY_1 = LocalDate.of(2026, 8, 1);
    private static final LocalDate DAY_2 = LocalDate.of(2026, 8, 2);
    private static final LocalDate DAY_3 = LocalDate.of(2026, 8, 3);
    private static final LocalDate DAY_4 = LocalDate.of(2026, 8, 4);

    private final PepsCalculator calculator = new PepsCalculator();
    private long nextId = 1;

    private InventoryMovement in(LocalDate date, int qty, String cost) {
        return movement(MovementDirection.IN, MovementReason.PURCHASE, date, qty, cost);
    }

    private InventoryMovement out(LocalDate date, int qty) {
        return movement(MovementDirection.OUT, MovementReason.REPAIR, date, qty, null);
    }

    private InventoryMovement movement(MovementDirection d, MovementReason r, LocalDate date, int qty, String cost) {
        InventoryMovement m = InventoryMovement.builder().direction(d).reason(r).quantity(qty).movementDate(date)
                .unitCost(cost == null ? null : new BigDecimal(cost)).build();
        ReflectionTestUtils.setField(m, "id", nextId++);
        return m;
    }

    private PepsResult run(InventoryMovement... movements) {
        List<InventoryMovement> ordered = new ArrayList<>(List.of(movements));
        ordered.sort(Comparator.comparing(InventoryMovement::getMovementDate).thenComparing(InventoryMovement::getId));
        return calculator.calculate(ordered, FALLBACK_COST);
    }

    private static void assertMoney(String expected, BigDecimal actual) {
        assertEquals(0, new BigDecimal(expected).compareTo(actual), "esperado " + expected + " pero fue " + actual);
    }

    @Test
    void referenceExampleFromTheStory() {
        PepsResult result = run(in(DAY_1, 10, "5"), in(DAY_2, 10, "6"), out(DAY_3, 12));

        var exit = result.movements().get(2);
        assertMoney("62", exit.totalCost());
        assertEquals(2, exit.consumptions().size());
        assertEquals(10, exit.consumptions().get(0).quantity());
        assertEquals(2, exit.consumptions().get(1).quantity());
        assertEquals(8, result.remainingQuantity());
        assertMoney("48", result.remainingValue());
        assertEquals(1, result.remainingLots().size());
    }

    @Test
    void entryCostIsQuantityTimesUnitCost() {
        assertMoney("50", run(in(DAY_1, 10, "5")).movements().getFirst().totalCost());
    }

    @Test
    void exitWithinASingleLotKeepsTheRestOfTheLot() {
        PepsResult result = run(in(DAY_1, 10, "5"), out(DAY_2, 4));
        assertMoney("20", result.movements().get(1).totalCost());
        assertEquals(6, result.remainingLots().getFirst().remainingQuantity());
    }

    @Test
    void exactlyExhaustedLotIsRemoved() {
        PepsResult result = run(in(DAY_1, 5, "5"), out(DAY_2, 5));
        assertTrue(result.remainingLots().isEmpty());
        assertMoney("0", result.remainingValue());
    }

    @Test
    void pastDatedEntryChangesTheConsumptionOfLaterExits() {
        InventoryMovement first = in(DAY_1, 10, "5");
        InventoryMovement third = in(DAY_3, 10, "6");
        InventoryMovement exit = out(DAY_4, 12);
        assertMoney("62", run(first, third, exit).movements().get(2).totalCost());

        // a cheaper entry registered afterwards but dated in between becomes the second lot
        InventoryMovement late = in(DAY_2, 10, "4");
        PepsResult recalculated = run(first, third, exit, late);
        var recalculatedExit = recalculated.movements().stream()
                .filter(m -> m.movementId().equals(exit.getId())).findFirst().orElseThrow();
        assertMoney("58", recalculatedExit.totalCost());
    }

    @Test
    void entryWithoutCostTakesTheLastKnownCost() {
        PepsResult result = run(in(DAY_1, 10, "5"), in(DAY_2, 10, "7"),
                movement(MovementDirection.IN, MovementReason.CUSTOMER_RETURN, DAY_3, 2, null));
        assertMoney("14", result.movements().get(2).totalCost());
    }

    @Test
    void entryWithoutCostAndNoPriorCostUsesTheFallback() {
        PepsResult result = run(movement(MovementDirection.IN, MovementReason.INITIAL_BALANCE, DAY_1, 3, null));
        assertMoney("3", result.movements().getFirst().totalCost());
    }

    @Test
    void exitBeyondAvailableUnitsIsAnInternalError() {
        assertThrows(IllegalStateException.class, () -> run(in(DAY_1, 2, "5"), out(DAY_2, 3)));
    }

    @Test
    void noMovementsMeansNothingRemaining() {
        PepsResult result = run();
        assertEquals(0, result.remainingQuantity());
        assertMoney("0", result.remainingValue());
    }
}
