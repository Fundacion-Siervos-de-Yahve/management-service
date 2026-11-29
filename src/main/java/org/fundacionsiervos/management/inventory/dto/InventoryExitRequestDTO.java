package org.fundacionsiervos.management.inventory.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import org.fundacionsiervos.management.inventory.entity.MovementReason;

import java.time.LocalDate;
import java.util.List;

public record InventoryExitRequestDTO(
        @NotNull(message = "El proveedor es obligatorio")
        Long supplierId,

        @NotNull(message = "El motivo de egreso es obligatorio")
        MovementReason reason,

        @NotNull(message = "La fecha es obligatoria")
        LocalDate movementDate,

        @Size(max = 255, message = "La referencia no puede superar los 255 caracteres")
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

            Long relatedMovementId
    ) {}
}
