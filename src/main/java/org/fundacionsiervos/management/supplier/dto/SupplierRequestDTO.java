package org.fundacionsiervos.management.supplier.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import org.springframework.util.StringUtils;

import static org.fundacionsiervos.management.common.GlobalConstants.CODE_MAX_LENGTH;

public record SupplierRequestDTO (
        @Size(max = 10, message = CODE_MAX_LENGTH)
        @Pattern(
                regexp = "^PR\\d+$",
                message = "El código debe comenzar con las letras 'PR' seguidas de números (Ejemplo: PR01)."
        )
        String code,

        @NotBlank(message = "El nombre del proveedor es obligatorio.")
        @Size(max = 150)
        String name,

        @Size(max = 20, message = "La cédula admite hasta 20 caracteres")
        String nationalId,

        @Size(max = 255, message = "La dirección admite hasta 255 caracteres")
        String address,

        @Size(max = 30, message = "El teléfono admite hasta 30 caracteres")
        String phone,

        @Size(max = 500, message = "Las observaciones admiten hasta 500 caracteres")
        String notes
) {
    public SupplierRequestDTO(String code, String name) {
        this(code, name, null, null, null, null);
    }

    public boolean hasCode () {
        return StringUtils.hasText(code);
    }

}
