package org.fundacionsiervos.management.product.dto;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import org.fundacionsiervos.management.product.entity.AcquisitionType;

public record UpdateProductRequestDTO(
        String code,

        String quitoCode,

        @NotBlank(message = "El nombre del producto es obligatorio")
        String name,

        String variant,

        AcquisitionType acquisitionType,

        @NotNull(message = "La categoría es obligatoria")
        Long categoryId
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

    public boolean hasCode() {
        return code != null && !code.isBlank();
    }

    public boolean hasQuitoCode() {
        return quitoCode != null && !quitoCode.isBlank();
    }

    public boolean hasAcquisitionType() {
        return acquisitionType != null;
    }
}

