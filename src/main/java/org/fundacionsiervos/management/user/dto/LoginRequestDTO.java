package org.fundacionsiervos.management.user.dto;

import jakarta.validation.constraints.NotBlank;

public record LoginRequestDTO(
        @NotBlank(message = "Escriba el usuario") String username,
        @NotBlank(message = "Escriba la contraseña") String password
) {}
