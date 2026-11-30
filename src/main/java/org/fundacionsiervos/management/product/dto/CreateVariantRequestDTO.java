package org.fundacionsiervos.management.product.dto;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;

import java.math.BigDecimal;

public record CreateVariantRequestDTO(
        @NotNull(message = "El proveedor es obligatorio")
        Long supplierId,

        @NotNull(message = "La categoría es obligatoria")
        Long categoryId,

        @NotBlank(message = "El código del producto padre es obligatorio")
        String productCode,

        @NotBlank(message = "El nombre de la variante es obligatorio")
        String variant,

        @PositiveOrZero(message = "El costo no puede ser negativo")
        BigDecimal costPrice,

        @PositiveOrZero(message = "El precio de venta no puede ser negativo")
        BigDecimal salePrice
) {
    @AssertTrue(message = "Si envías ambos precios, el precio de venta no puede ser menor al costo")
    @JsonIgnore
    public boolean isPriceRangeValidIfBothPresent() {
        if (costPrice != null && salePrice != null) {
            return salePrice.compareTo(costPrice) >= 0;
        }
        return true;
    }
}

