package org.fundacionsiervos.management.obligation.dto;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

import java.time.LocalDate;
import java.util.List;

public record PaySupplierRequestDTO(
        @NotEmpty(message = "Elija qué se pagó")
        List<@NotNull(message = "La línea no puede ser nula") Long> lineIds,

        /* Today when omitted. */
        LocalDate date
) {}
