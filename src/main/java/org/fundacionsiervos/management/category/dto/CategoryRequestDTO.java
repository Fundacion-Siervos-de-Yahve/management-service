package org.fundacionsiervos.management.category.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import org.springframework.util.StringUtils;

import static org.fundacionsiervos.management.common.GlobalConstants.CODE_MAX_LENGTH;

public record CategoryRequestDTO (
        @Size(max = 10, message = CODE_MAX_LENGTH)
        @Pattern(
                regexp = "^\\d{2,}$",
                message = "El código debe contener al menos 2 dígitos."
        )
        String code,

        @NotBlank(message = "El nombre de la categoría es obligatoria.")
        @Size(max = 150)
        String name
) {
    public boolean hasCode () {
        return StringUtils.hasText(code);
    }

}
