package org.fundacionsiervos.management.inventory.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

public record ClosingRequestDTO(
        @NotBlank(message = "El mes a cerrar es obligatorio")
        @Pattern(regexp = "^\\d{4}-(0[1-9]|1[0-2])$", message = "El mes debe tener el formato AAAA-MM")
        String period
) {}
