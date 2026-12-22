package com.route.lms.common.seed;

import com.route.lms.common.config.AppProperties;
import com.route.lms.user.entity.Role;
import com.route.lms.user.entity.User;
import com.route.lms.user.repository.UserRepository;
import com.route.lms.user.service.UserService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import java.time.Clock;
import java.time.LocalDateTime;

/**
 * Creates the first admin from ADMIN_EMAIL and ADMIN_PASSWORD if there is no admin yet.
 * Needed in production: there is no sample data there, and no endpoint can create an admin.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class AdminBootstrap implements ApplicationRunner {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final AppProperties properties;
    private final Clock clock;

    @Override
    public void run(ApplicationArguments args) {
        AppProperties.Admin admin = properties.admin();
        if (userRepository.existsByRole(Role.ADMIN)) {
            return;
        }
        if (!StringUtils.hasText(admin.email()) || !StringUtils.hasText(admin.password())) {
            log.warn("There is no admin. Set ADMIN_EMAIL and ADMIN_PASSWORD, then restart.");
            return;
        }
        userRepository.save(User.builder()
                .fullName("Administrator")
                .email(UserService.normalizeEmail(admin.email()))
                .password(passwordEncoder.encode(admin.password()))
                .role(Role.ADMIN)
                .createdAt(LocalDateTime.now(clock))
                .build());
        log.info("Created the first admin account");
    }
}
