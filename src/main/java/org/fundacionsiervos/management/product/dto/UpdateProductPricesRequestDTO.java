package org.fundacionsiervos.management.product.dto;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.math.BigDecimal;
import java.util.List;

public record UpdateProductPricesRequestDTO(
        @NotNull(message = "El ID del proveedor es obligatorio")
        Long supplierId,

        @NotBlank(message = "El código del producto es obligatorio")
        String productCode,

        List<String> skus,

        @Positive(message = "El nuevo precio de costo debe ser un valor positivo")
        BigDecimal newCostPrice,

        @Positive(message = "El nuevo precio de venta debe ser un valor positivo")
        BigDecimal newSalePrice
) {
    @AssertTrue(message = "Debes enviar al menos un precio nuevo (costo o venta)")
    @JsonIgnore
    public boolean isAtLeastOnePriceProvided() {
        return newCostPrice != null || newSalePrice != null;
    }
}

