package com.shop.auth.service;

import com.shop.auth.entity.Role;
import com.shop.auth.entity.User;
import com.shop.auth.repository.UserRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.util.Optional;

/**
 * Creates the admin account from ADMIN_USERNAME / ADMIN_PASSWORD at startup,
 * so that no usable admin password is stored in the repository.
 * An admin that already has a working password is never changed.
 */
@Component
@Slf4j
public class AdminInitializer implements ApplicationRunner {

    /** Written by migration V5. It is not a BCrypt hash, so no password can match it. */
    static final String LOCKED_PASSWORD = "!";
    static final int MIN_PASSWORD_LENGTH = 12;

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final String username;
    private final String password;

    public AdminInitializer(UserRepository userRepository,
                            PasswordEncoder passwordEncoder,
                            @Value("${app.admin.username}") String username,
                            @Value("${app.admin.password}") String password) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.username = username.trim().toLowerCase();
        this.password = password;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (password.isBlank()) {
            log.info("ADMIN_PASSWORD is not set, skipping admin setup");
            return;
        }
        if (password.length() < MIN_PASSWORD_LENGTH) {
            throw new IllegalStateException(
                    "ADMIN_PASSWORD must have at least " + MIN_PASSWORD_LENGTH + " characters");
        }

        Optional<User> existing = userRepository.findByUsername(username);
        if (existing.isEmpty()) {
            userRepository.save(User.builder()
                    .username(username)
                    .password(passwordEncoder.encode(password))
                    .role(Role.ADMIN)
                    .build());
            log.info("Admin account created");
            return;
        }

        User user = existing.get();
        if (user.getRole() != Role.ADMIN) {
            // Never promote: anyone could have registered this username.
            throw new IllegalStateException("ADMIN_USERNAME belongs to an account that is not an admin");
        }
        if (LOCKED_PASSWORD.equals(user.getPassword())) {
            user.setPassword(passwordEncoder.encode(password));
            userRepository.save(user);
            log.info("Locked admin account activated");
        }
    }
}
