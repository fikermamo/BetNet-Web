package com.realestate.config;

import com.realestate.domain.entity.User;
import com.realestate.domain.enums.AccountStatus;
import com.realestate.domain.enums.RoleName;
import com.realestate.repository.user.RoleRepository;
import com.realestate.repository.user.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.annotation.Order;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.UUID;

/**
 * Optionally provisions an initial administrator ONLY when explicit environment variables
 * (BETNET_BOOTSTRAP_ADMIN_EMAIL and BETNET_BOOTSTRAP_ADMIN_PASSWORD) are supplied.
 * Never embeds hardcoded default credentials in source code or Flyway migrations.
 */
@Component
@Order(2)
public class BootstrapAdminInitializer implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(BootstrapAdminInitializer.class);

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final PasswordEncoder passwordEncoder;
    private final String adminEmail;
    private final String adminPassword;
    private final String adminFullName;

    public BootstrapAdminInitializer(
            UserRepository userRepository,
            RoleRepository roleRepository,
            PasswordEncoder passwordEncoder,
            @Value("${BETNET_BOOTSTRAP_ADMIN_EMAIL:}") String adminEmail,
            @Value("${BETNET_BOOTSTRAP_ADMIN_PASSWORD:}") String adminPassword,
            @Value("${BETNET_BOOTSTRAP_ADMIN_NAME:Platform Administrator}") String adminFullName) {
        this.userRepository = userRepository;
        this.roleRepository = roleRepository;
        this.passwordEncoder = passwordEncoder;
        this.adminEmail = adminEmail;
        this.adminPassword = adminPassword;
        this.adminFullName = adminFullName;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (adminEmail == null || adminEmail.isBlank() || adminPassword == null || adminPassword.isBlank()) {
            return;
        }
        String normalized = adminEmail.trim().toLowerCase();
        if (userRepository.existsByEmail(normalized)) {
            return;
        }
        Instant now = Instant.now();
        UUID id = UUID.randomUUID();
        userRepository.insert(new User(
                id,
                adminFullName.trim(),
                normalized,
                null,
                passwordEncoder.encode(adminPassword),
                AccountStatus.ACTIVE,
                now,
                null,
                now,
                now
        ));
        roleRepository.assignRole(id, RoleName.ADMIN, now);
        log.info("Bootstrapped initial administrator userId={}", id);
    }
}
