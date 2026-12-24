package org.fundacionsiervos.management.user.service;

import lombok.extern.slf4j.Slf4j;
import org.fundacionsiervos.management.user.entity.AppUser;
import org.fundacionsiervos.management.user.entity.Role;
import org.fundacionsiervos.management.user.repository.AppUserRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDateTime;

/**
 * Creates the first users from configuration, so no password lives in the repository.
 * Format: {@code username:Full name:password;username:Full name:password}. Existing users are left untouched.
 */
@Slf4j
@Component
public class InitialUsers implements ApplicationRunner {
    private static final String USER_SEPARATOR = ";";
    private static final String FIELD_SEPARATOR = ":";
    private static final int FIELDS = 3;

    private final AppUserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final Clock clock;
    private final String configured;
    private final String admins;

    public InitialUsers(AppUserRepository userRepository, PasswordEncoder passwordEncoder, Clock clock,
                        @Value("${app.security.initial-users:}") String configured,
                        @Value("${app.security.admin-users:}") String admins) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.clock = clock;
        this.configured = configured;
        this.admins = admins;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        createAll(admins, true);
        createAll(configured, false);
        if (!userRepository.existsByRoleAndActiveTrue(Role.ADMIN)) {
            log.warn("There is no administrator. Set APP_ADMIN_USERS and restart.");
        }
    }

    private void createAll(String entries, boolean admin) {
        for (String entry : entries.split(USER_SEPARATOR)) {
            if (!entry.isBlank()) {
                create(entry.strip(), admin);
            }
        }
    }

    /** An existing user keeps its password; being listed as administrator promotes it. */
    private void create(String entry, boolean admin) {
        String[] fields = entry.split(FIELD_SEPARATOR, FIELDS);
        if (fields.length != FIELDS || fields[0].isBlank() || fields[1].isBlank() || fields[2].isBlank()) {
            // The entry is not logged: it carries a password.
            log.warn("Ignored an initial user that is not written as username:Full name:password");
            return;
        }
        String username = fields[0].strip();
        AppUser user = userRepository.findByUsername(username).orElseGet(() -> {
            log.info("Created initial user '{}'", username);
            return userRepository.save(new AppUser(username, fields[1].strip(), passwordEncoder.encode(fields[2]),
                    LocalDateTime.now(clock)));
        });
        if (admin) {
            user.promoteToAdmin();
        }
    }
}
