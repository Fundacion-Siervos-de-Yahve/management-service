package org.fundacionsiervos.management.inventory.dto;

import org.fundacionsiervos.management.inventory.entity.MovementDirection;
import org.fundacionsiervos.management.inventory.entity.MovementReason;
import org.fundacionsiervos.management.product.entity.AcquisitionType;

import java.math.BigDecimal;
import java.time.LocalDate;

public record KardexEntryDTO(
        Long movementId,
        LocalDate movementDate,
        MovementDirection direction,
        MovementReason reason,
        Integer quantity,
        String reference,
        BigDecimal unitCost,
        AcquisitionType acquisitionType,
        Long relatedMovementId,
        int balance
) {}
