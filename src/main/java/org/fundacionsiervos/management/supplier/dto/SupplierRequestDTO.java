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
        String name
) {
    public boolean hasCode () {
        return StringUtils.hasText(code);
    }

}
