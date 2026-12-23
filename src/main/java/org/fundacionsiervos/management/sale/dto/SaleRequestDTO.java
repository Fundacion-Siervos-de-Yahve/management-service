package org.fundacionsiervos.management.sale.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import org.fundacionsiervos.management.sale.entity.SaleType;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/** Prices are not sent: a sale always uses the article's current PVP. */
public record SaleRequestDTO(
        @NotNull(message = "El cliente es obligatorio")
        Long customerId,

        @NotNull(message = "La fecha es obligatoria")
        LocalDate saleDate,

        @NotEmpty(message = "Debe agregar al menos un artículo")
        List<@Valid @NotNull(message = "La línea no puede ser nula") Line> lines,

        @PositiveOrZero(message = "El transporte no puede ser negativo")
        @Digits(integer = 10, fraction = 2, message = "El transporte admite hasta 2 decimales")
        BigDecimal transport,

        @PositiveOrZero(message = "El valor de otros no puede ser negativo")
        @Digits(integer = 10, fraction = 2, message = "Otros admite hasta 2 decimales")
        BigDecimal other,

        @PositiveOrZero(message = "La donación no puede ser negativa")
        @Digits(integer = 10, fraction = 2, message = "La donación admite hasta 2 decimales")
        BigDecimal donation,

        @Size(max = 500, message = "La observación es demasiado larga")
        String notes,

        /* Proforma this sale comes from, if any. Prices are the current ones, not the quoted ones. */
        Long proformaId,

        List<@Valid @NotNull(message = "El pago no puede ser nulo") PaymentRequestDTO> payments,

        /* CASH when omitted. */
        SaleType type,

        /* Deadline to pay; only for credit. */
        LocalDate dueDate
) {
    /** An article ({@code productId}) or a service written by hand (description and price). */
    public record Line(
            Long productId,

            @NotNull(message = "La cantidad es obligatoria")
            @Positive(message = "La cantidad debe ser mayor a cero")
            Integer quantity,

            @Size(max = 150, message = "La descripción es demasiado larga")
            String description,

            @Positive(message = "El precio debe ser mayor a cero")
            @Digits(integer = 8, fraction = 2, message = "El precio admite hasta 2 decimales")
            BigDecimal unitPrice
    ) {}
}
