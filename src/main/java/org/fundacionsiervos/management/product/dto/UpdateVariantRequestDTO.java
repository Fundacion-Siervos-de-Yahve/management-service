package org.fundacionsiervos.management.product.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record UpdateVariantRequestDTO(
        @NotBlank(message = "El nombre de la variante es obligatorio")
        @Size(max = 150, message = "La variante no puede superar los 150 caracteres")
        String variant
) {}
