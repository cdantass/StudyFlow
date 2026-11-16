package com.studyflow.AI.security;

import com.studyflow.AI.entity.User;
import com.studyflow.AI.entity.enums.UserRole;
import com.studyflow.AI.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Component
@RequiredArgsConstructor
public class AdminBootstrap implements ApplicationRunner {

    private static final int MIN_PASSWORD_LENGTH = 12;

    private final UserRepository userRepository;

    private final PasswordEncoder passwordEncoder;

    @Value("${app.admin.email:}")
    private String adminEmail;

    @Value("${app.admin.password:}")
    private String adminPassword;

    @Override
    @Transactional
    public void run(ApplicationArguments args) {

        if (adminEmail == null || adminEmail.isBlank()
                || adminPassword == null || adminPassword.isBlank()) {
            return;
        }

        String email = adminEmail.trim();

        User existing = userRepository.findByEmailIgnoreCase(email).orElse(null);

        if (existing != null) {
            if (existing.getRole() != UserRole.ADMIN || !Boolean.TRUE.equals(existing.getActive())) {
                existing.setRole(UserRole.ADMIN);
                existing.setActive(true);
                userRepository.save(existing);
                log.info("Existing user promoted to ADMIN via ADMIN_EMAIL");
            }
            return;
        }

        if (adminPassword.length() < MIN_PASSWORD_LENGTH) {
            throw new IllegalStateException(
                    "ADMIN_PASSWORD must have at least " + MIN_PASSWORD_LENGTH + " characters"
            );
        }

        User admin = new User();
        admin.setName("Administrador");
        admin.setEmail(email);
        admin.setPassword(passwordEncoder.encode(adminPassword));
        admin.setActive(true);
        admin.setRole(UserRole.ADMIN);
        userRepository.save(admin);

        log.info("Initial ADMIN user created");
    }
}