package org.fundacionsiervos.management.inventory.dto;

import org.fundacionsiervos.management.inventory.entity.InventoryMovement;
import org.fundacionsiervos.management.inventory.entity.MovementDirection;
import org.fundacionsiervos.management.inventory.entity.MovementReason;
import org.fundacionsiervos.management.product.entity.AcquisitionType;

import java.math.BigDecimal;
import java.time.LocalDate;

public record InventoryMovementResponseDTO(
        Long id,
        String documentCode,
        Long productId,
        MovementDirection direction,
        MovementReason reason,
        Integer quantity,
        LocalDate movementDate,
        String reference,
        BigDecimal unitCost,
        AcquisitionType acquisitionType,
        String createdBy
) {
    public static InventoryMovementResponseDTO from(InventoryMovement m) {
        return new InventoryMovementResponseDTO(m.getId(), m.getDocumentCode(), m.getProduct().getId(), m.getDirection(),
                m.getReason(), m.getQuantity(), m.getMovementDate(), m.getReference(),
                m.getUnitCost(), m.getAcquisitionType(), m.getCreatedBy());
    }
}
