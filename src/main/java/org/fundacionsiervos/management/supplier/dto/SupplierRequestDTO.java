package org.fundacionsiervos.management.supplier.dto;

import io.swagger.v3.oas.annotations.Hidden;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import org.springframework.util.StringUtils;

public record SupplierRequestDTO (
        @Size(max = 10, message = "El código de proveedor es demasiado largo (máximo 10 caracteres).")
        @Pattern(
                regexp = "^PR\\d+$",
                message = "El código debe comenzar con las letras 'PR' seguidas de números (Ejemplo: PR01)."
        )
        String code,

        @NotNull(message = "El nombre del proveedor es obligatorio.")
        String name
) {
    public boolean hasCode () {
        return StringUtils.hasText(code);
    }

    @Hidden
    public int getNumericValueFromCode() {
        return Integer.parseInt(this.code.substring(2));
    }
}
