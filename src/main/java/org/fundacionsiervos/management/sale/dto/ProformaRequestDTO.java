package org.fundacionsiervos.management.sale.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public record ProformaRequestDTO(
        @NotNull(message = "El cliente es obligatorio")
        Long customerId,

        @NotNull(message = "La fecha es obligatoria")
        LocalDate date,

        @NotEmpty(message = "Debe agregar al menos un artículo")
        List<SaleRequestDTO.@Valid @NotNull(message = "La línea no puede ser nula") Line> lines,

        @PositiveOrZero(message = "El transporte no puede ser negativo")
        @Digits(integer = 10, fraction = 2, message = "El transporte admite hasta 2 decimales")
        BigDecimal transport,

        @PositiveOrZero(message = "El valor de otros no puede ser negativo")
        @Digits(integer = 10, fraction = 2, message = "Otros admite hasta 2 decimales")
        BigDecimal other,

        @Size(max = 500, message = "La observación es demasiado larga")
        String notes
) {}
