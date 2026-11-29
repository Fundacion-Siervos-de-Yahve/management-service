package org.fundacionsiervos.management.product.dto;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.validation.constraints.*;
import org.fundacionsiervos.management.product.entity.AcquisitionType;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;

import static org.fundacionsiervos.management.common.GlobalConstants.CODE_MAX_LENGTH;

public record ProductRequestDTO (
        @Pattern(regexp = "^\\d*$", message = "El código del producto debe ser numérico")
        String code,

        @Size(max = 10, message = CODE_MAX_LENGTH)
        @Pattern(
                regexp = "^[a-zA-Z0-9-]{2,}$",
                message = "El código de Quito debe tener al menos 2 caracteres (letras, números o guiones)")
        String quitoCode,

        @NotBlank(message = "El nombre del producto es obligatoria.")
        @Size(max = 150)
        String name,

        @Size(max = 150, message = "La variante del producto no puede exceder los 150 caracteres.")
        String variant,

        @NotNull(message = "El precio de venta es obligatorio.")
        @PositiveOrZero(message = "El precio de venta no puede ser negativo.")
        BigDecimal salePrice,

        @NotNull(message = "El precio de costo es obligatorio.")
        @PositiveOrZero(message = "El precio de costo no puede ser negativo.")
        BigDecimal costPrice,

        AcquisitionType acquisitionType,

        @NotNull(message = "La categoría del producto es obligatoria.")
        Long categoryId,

        @NotNull(message = "El proveedor del producto es obligatorio.")
        Long supplierId
) {

    @AssertTrue(message = "Si envías código de Quito, el tipo de adquisición no puede ser distinto de QUITO")
    @JsonIgnore
    public boolean isAcquisitionTypeConsistent() {
        if (hasQuitoCode() && hasAcquisitionType()) {
            return acquisitionType == AcquisitionType.QUITO;
        }
        return true;
    }

    @AssertTrue(message = "Si no envías código de Quito, debes especificar el tipo de adquisición (GYE_COMPRADA o GYE_CONSIGNACION)")
    @JsonIgnore
    public boolean isAcquisitionTypePresentWhenNeeded() {
        if (!hasQuitoCode()) {
            return hasAcquisitionType() && acquisitionType != AcquisitionType.QUITO;
        }
        return true;
    }

    @AssertTrue(message = "El precio de venta no puede ser menor al precio de costo")
    @JsonIgnore
    public boolean isSalePriceGreaterThanCostPrice() {
        if (salePrice == null || costPrice == null) {
            return true;
        }
        return salePrice.compareTo(costPrice) >= 0;
    }

    public boolean hasProductCode() {
        return StringUtils.hasText(code);
    }

    public boolean hasQuitoCode() {
        return StringUtils.hasText(quitoCode);
    }

    public boolean hasVariant() {
        return StringUtils.hasText(variant);
    }

    public boolean hasAcquisitionType() {
        return acquisitionType != null;
    }
}
