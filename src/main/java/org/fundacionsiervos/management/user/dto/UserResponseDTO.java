package org.fundacionsiervos.management.user.dto;

import org.fundacionsiervos.management.user.entity.AppUser;
import org.fundacionsiervos.management.user.entity.Role;

public record UserResponseDTO(Long id, String username, String fullName, Role role, boolean active) {
    public static UserResponseDTO from(AppUser user) {
        return new UserResponseDTO(user.getId(), user.getUsername(), user.getFullName(), user.getRole(), user.isActive());
    }
}
