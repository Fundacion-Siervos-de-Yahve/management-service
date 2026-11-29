package org.fundacionsiervos.management.inventory;

import org.fundacionsiervos.management.inventory.entity.InventoryMovement;
import org.fundacionsiervos.management.inventory.entity.MovementDirection;
import org.fundacionsiervos.management.inventory.entity.MovementReason;
import org.fundacionsiervos.management.product.entity.AcquisitionType;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.*;

class InventoryMovementTest {

    @Test
    void reasonsRespectTheirDirection() {
        assertTrue(MovementReason.PURCHASE.allows(MovementDirection.IN));
        assertFalse(MovementReason.PURCHASE.allows(MovementDirection.OUT));
        assertTrue(MovementReason.REPAIR.allows(MovementDirection.OUT));
        assertFalse(MovementReason.REPAIR.allows(MovementDirection.IN));
        assertTrue(MovementReason.DONATION.allows(MovementDirection.IN));
        assertTrue(MovementReason.DONATION.allows(MovementDirection.OUT));
        assertTrue(MovementReason.ADJUSTMENT.allows(MovementDirection.IN));
        assertTrue(MovementReason.ADJUSTMENT.allows(MovementDirection.OUT));
    }

    @Test
    void builderRejectsInvalidReasonDirection() {
        assertThrows(IllegalArgumentException.class, () -> InventoryMovement.builder()
                .direction(MovementDirection.OUT).reason(MovementReason.PURCHASE)
                .quantity(1).movementDate(LocalDate.now()).acquisitionType(AcquisitionType.QUITO).build());
    }

    @Test
    void setsCreatedAtAndKeepsExplicitAcquisitionType() {
        InventoryMovement m = InventoryMovement.builder()
                .direction(MovementDirection.IN).reason(MovementReason.PURCHASE)
                .quantity(5).movementDate(LocalDate.now()).acquisitionType(AcquisitionType.GYE_COMPRADA).build();
        assertNotNull(m.getCreatedAt());
        assertEquals(AcquisitionType.GYE_COMPRADA, m.getAcquisitionType());
    }
}
