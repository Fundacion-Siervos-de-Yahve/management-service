package org.fundacionsiervos.management.sale.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import org.fundacionsiervos.management.sale.entity.PaymentMethod;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public record SaleReturnRequestDTO(
        @NotNull(message = "La fecha es obligatoria")
        LocalDate date,

        @NotEmpty(message = "Indique qué artículos se devuelven")
        List<@Valid @NotNull(message = "La línea no puede ser nula") Line> lines,

        @PositiveOrZero(message = "El dinero devuelto no puede ser negativo")
        @Digits(integer = 10, fraction = 2, message = "El dinero devuelto admite hasta 2 decimales")
        BigDecimal refund,

        @Size(max = 500, message = "La observación es demasiado larga")
        String notes,

        PaymentMethod refundMethod,

        Long bankAccountId
) {
    public record Line(
            @NotNull(message = "La línea de la venta es obligatoria")
            Long lineId,

            @NotNull(message = "La cantidad es obligatoria")
            @Positive(message = "La cantidad debe ser mayor a cero")
            Integer quantity
    ) {}
}
