package org.fundacionsiervos.management.inventory.dto;

import static org.fundacionsiervos.management.inventory.InventoryConstants.REFERENCE_MAX_LENGTH;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import org.fundacionsiervos.management.inventory.entity.MovementReason;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public record InventoryEntryRequestDTO(
        @NotNull(message = "El proveedor es obligatorio")
        Long supplierId,

        @NotNull(message = "El motivo de ingreso es obligatorio")
        MovementReason reason,

        @NotNull(message = "La fecha es obligatoria")
        LocalDate movementDate,

        @Size(max = REFERENCE_MAX_LENGTH, message = "La referencia es demasiado larga")
        String reference,

        @NotEmpty(message = "Debe enviar al menos una línea")
        List<@Valid @NotNull(message = "La línea no puede ser nula") Line> lines
) {
    public record Line(
            @NotNull(message = "El producto es obligatorio")
            Long productId,

            @NotNull(message = "La cantidad es obligatoria")
            @Positive(message = "La cantidad debe ser mayor a cero")
            Integer quantity,

            @PositiveOrZero(message = "El costo unitario no puede ser negativo")
            BigDecimal unitCost,

            @PositiveOrZero(message = "El nuevo precio de venta no puede ser negativo")
            BigDecimal newSalePrice,

            @PositiveOrZero(message = "El nuevo precio de costo no puede ser negativo")
            BigDecimal newCostPrice
    ) {}
}
