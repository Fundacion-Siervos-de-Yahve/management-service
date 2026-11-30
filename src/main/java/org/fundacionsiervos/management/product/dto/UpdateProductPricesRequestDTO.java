package org.fundacionsiervos.management.product.dto;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;

import java.math.BigDecimal;
import java.util.List;

public record UpdateProductPricesRequestDTO(
        @NotNull(message = "El ID del proveedor es obligatorio")
        Long supplierId,

        @NotNull(message = "La categoría es obligatoria")
        Long categoryId,

        @NotBlank(message = "El código del producto es obligatorio")
        String productCode,

        List<Long> ids,

        @PositiveOrZero(message = "El nuevo precio de costo no puede ser negativo")
        BigDecimal newCostPrice,

        @PositiveOrZero(message = "El nuevo precio de venta no puede ser negativo")
        BigDecimal newSalePrice
) {
    @AssertTrue(message = "Debes enviar al menos un precio nuevo (costo o venta)")
    @JsonIgnore
    public boolean isAtLeastOnePriceProvided() {
        return newCostPrice != null || newSalePrice != null;
    }
}

