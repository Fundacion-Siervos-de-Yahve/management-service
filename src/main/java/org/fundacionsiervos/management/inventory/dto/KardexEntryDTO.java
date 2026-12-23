package org.fundacionsiervos.management.inventory.dto;

import org.fundacionsiervos.management.inventory.entity.MovementDirection;
import org.fundacionsiervos.management.inventory.entity.MovementReason;
import org.fundacionsiervos.management.product.entity.AcquisitionType;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/**
 * One kardex row. Entries and exits show quantity, unit cost and total (PEPS); the balance shows the
 * resulting units and their value.
 *
 * @param unitCost       cost recorded on the movement (may be null)
 * @param effectiveUnitCost cost used by PEPS: the lot cost for an entry, the weighted average of the consumed lots for an exit
 * @param totalCost      quantity valued at PEPS cost
 * @param consumptions   lots consumed by an exit (empty for entries)
 */
public record KardexEntryDTO(
        Long movementId,
        String documentCode,
        LocalDate movementDate,
        MovementDirection direction,
        MovementReason reason,
        Integer quantity,
        String reference,
        BigDecimal unitCost,
        BigDecimal effectiveUnitCost,
        BigDecimal totalCost,
        List<LotConsumptionDTO> consumptions,
        AcquisitionType acquisitionType,
        Long relatedMovementId,
        int balance,
        BigDecimal balanceValue,
        String createdBy
) {
    public record LotConsumptionDTO(Long lotMovementId, int quantity, BigDecimal unitCost, BigDecimal totalCost) {}
}
