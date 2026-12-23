package org.fundacionsiervos.management.user.service;

import lombok.extern.slf4j.Slf4j;
import org.fundacionsiervos.management.user.entity.AppUser;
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

    public InitialUsers(AppUserRepository userRepository, PasswordEncoder passwordEncoder, Clock clock,
                        @Value("${app.security.initial-users:}") String configured) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.clock = clock;
        this.configured = configured;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        for (String entry : configured.split(USER_SEPARATOR)) {
            if (!entry.isBlank()) {
                create(entry.strip());
            }
        }
        if (userRepository.count() == 0) {
            log.warn("There are no users and nobody can log in. Set APP_INITIAL_USERS and restart.");
        }
    }

    private void create(String entry) {
        String[] fields = entry.split(FIELD_SEPARATOR, FIELDS);
        if (fields.length != FIELDS || fields[0].isBlank() || fields[1].isBlank() || fields[2].isBlank()) {
            // The entry is not logged: it carries a password.
            log.warn("Ignored an initial user that is not written as username:Full name:password");
            return;
        }
        String username = fields[0].strip();
        if (userRepository.findByUsername(username).isEmpty()) {
            userRepository.save(new AppUser(username, fields[1].strip(), passwordEncoder.encode(fields[2]), LocalDateTime.now(clock)));
            log.info("Created initial user '{}'", username);
        }
    }
}
