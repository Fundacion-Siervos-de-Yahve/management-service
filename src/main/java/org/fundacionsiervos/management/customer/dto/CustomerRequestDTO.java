package org.fundacionsiervos.management.customer.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/** Only the name is required. */
public record CustomerRequestDTO(
        @NotBlank(message = "El nombre del cliente es obligatorio")
        @Size(max = 150, message = "El nombre es demasiado largo")
        String name,

        @Pattern(regexp = "^\\s*(\\d{10}|\\d{13})?\\s*$", message = "La cédula tiene 10 dígitos (o 13 si es RUC)")
        String nationalId,

        @Size(max = 255, message = "La dirección es demasiado larga")
        String address,

        @Size(max = 30, message = "El teléfono es demasiado largo")
        String phone,

        @Size(max = 30, message = "El celular es demasiado largo")
        String mobile,

        @Email(message = "El correo no es válido")
        @Size(max = 150, message = "El correo es demasiado largo")
        String email
) {}
