package org.fundacionsiervos.management.product.dto;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.math.BigDecimal;

public record CreateVariantRequestDTO(
        @NotNull(message = "El proveedor es obligatorio")
        Long supplierId,

        @NotBlank(message = "El código del producto padre es obligatorio")
        String productCode,

        @NotBlank(message = "El nombre de la variante es obligatorio")
        String variant,

        @Positive(message = "El costo debe ser mayor a cero")
        BigDecimal costPrice,

        @Positive(message = "El precio de venta debe ser mayor a cero")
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

