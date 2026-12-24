package org.fundacionsiervos.management.user.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.fundacionsiervos.management.change.entity.ChangedEntity;
import org.fundacionsiervos.management.change.service.ChangeLogger;
import org.fundacionsiervos.management.change.service.Snapshots;
import org.fundacionsiervos.management.common.audit.CurrentUser;
import org.fundacionsiervos.management.user.dto.UserRequestDTOs;
import org.fundacionsiervos.management.user.dto.UserResponseDTO;
import org.fundacionsiervos.management.user.entity.AppUser;
import org.fundacionsiervos.management.user.entity.Role;
import org.fundacionsiervos.management.user.repository.AppUserRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class UserAdminService {
    private final AppUserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final ChangeLogger changeLogger;
    private final Clock clock;

    @Transactional(readOnly = true)
    public List<UserResponseDTO> findAll() {
        return userRepository.findAllByOrderByUsername().stream().map(UserResponseDTO::from).toList();
    }

    @Transactional
    public UserResponseDTO create(UserRequestDTOs.Create request) {
        String username = request.username().strip();
        if (userRepository.findByUsername(username).isPresent()) {
            throw new UserRuleException("Ya existe el usuario " + username);
        }
        AppUser user = new AppUser(username, request.fullName().strip(), passwordEncoder.encode(request.password()),
                LocalDateTime.now(clock));
        user.update(user.getFullName(), request.role(), true);
        userRepository.save(user);
        changeLogger.created(ChangedEntity.USER, user.getId(), username);
        log.info("User created: '{}'", username);
        return UserResponseDTO.from(user);
    }

    /** Nobody can lock themselves out, which also means there is always an administrator. */
    @Transactional
    public UserResponseDTO update(Long id, UserRequestDTOs.Update request) {
        AppUser user = get(id);
        boolean self = CurrentUser.username().map(user.getUsername()::equalsIgnoreCase).orElse(false);
        if (self && (!request.active() || request.role() != Role.ADMIN)) {
            throw new UserRuleException("No puede quitarse a sí mismo el acceso de administrador");
        }
        var before = Snapshots.of(user);
        user.update(request.fullName().strip(), request.role(), request.active());
        changeLogger.changed(ChangedEntity.USER, id, user.getUsername(), before, Snapshots.of(user));
        return UserResponseDTO.from(user);
    }

    @Transactional
    public void changePassword(Long id, String password) {
        AppUser user = get(id);
        user.changePassword(passwordEncoder.encode(password));
        changeLogger.action(ChangedEntity.USER, id, user.getUsername(), "Contraseña cambiada");
        log.info("Password changed: '{}'", user.getUsername());
    }

    /** Anyone changes their own password, proving they know the current one. */
    @Transactional
    public void changeOwnPassword(String username, String currentPassword, String password) {
        AppUser user = userRepository.findByUsername(username)
                .orElseThrow(() -> new UserRuleException("El usuario no existe"));
        if (!passwordEncoder.matches(currentPassword, user.getPasswordHash())) {
            throw new UserRuleException("La contraseña actual no es correcta");
        }
        changePassword(user.getId(), password);
    }

    private AppUser get(Long id) {
        return userRepository.findById(id).orElseThrow(() -> new UserRuleException("El usuario no existe"));
    }
}
