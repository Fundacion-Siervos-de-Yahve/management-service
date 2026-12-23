package org.fundacionsiervos.management.user.dto;

import jakarta.validation.constraints.*;
import org.fundacionsiervos.management.user.entity.Role;

public final class UserRequestDTOs {
    /** Shortest password accepted. */
    public static final int PASSWORD_MIN = 6;
    private static final int PASSWORD_MAX = 72; // BCrypt ignores anything longer
    private static final String PASSWORD_LENGTH = "La contraseña debe tener entre 6 y 72 caracteres";

    private UserRequestDTOs() {}

    public record Create(
            @NotBlank(message = "Escriba el usuario")
            @Pattern(regexp = "^[a-zA-Z0-9._-]{3,50}$",
                    message = "El usuario tiene entre 3 y 50 letras o números, sin espacios")
            String username,

            @NotBlank(message = "Escriba el nombre")
            @Size(max = 100, message = "El nombre es demasiado largo")
            String fullName,

            @NotNull(message = "Escriba la contraseña")
            @Size(min = PASSWORD_MIN, max = PASSWORD_MAX, message = PASSWORD_LENGTH)
            String password,

            @NotNull(message = "Elija el tipo de usuario")
            Role role
    ) {}

    public record Update(
            @NotBlank(message = "Escriba el nombre")
            @Size(max = 100, message = "El nombre es demasiado largo")
            String fullName,

            @NotNull(message = "Elija el tipo de usuario")
            Role role,

            boolean active
    ) {}

    public record OwnPassword(
            @NotBlank(message = "Escriba su contraseña actual")
            String currentPassword,

            @NotNull(message = "Escriba la contraseña nueva")
            @Size(min = PASSWORD_MIN, max = PASSWORD_MAX, message = PASSWORD_LENGTH)
            String password
    ) {}

    public record Password(
            @NotNull(message = "Escriba la contraseña")
            @Size(min = PASSWORD_MIN, max = PASSWORD_MAX, message = PASSWORD_LENGTH)
            String password
    ) {}
}
