package org.fundacionsiervos.management.sale.dto;

import jakarta.validation.constraints.*;
import org.fundacionsiervos.management.sale.entity.PaymentMethod;

import java.math.BigDecimal;
import java.time.LocalDate;

/** {@code date} defaults to the sale date (first payments) or today. */
public record PaymentRequestDTO(
        @NotNull(message = "La forma de pago es obligatoria")
        PaymentMethod method,

        @NotNull(message = "El valor del pago es obligatorio")
        @Positive(message = "El valor del pago debe ser mayor a cero")
        @Digits(integer = 10, fraction = 2, message = "El pago admite hasta 2 decimales")
        BigDecimal amount,

        Long bankAccountId,

        @Size(max = 40, message = "El número de comprobante es demasiado largo")
        String referenceNumber,

        LocalDate date
) {}
