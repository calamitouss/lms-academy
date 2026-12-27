package com.route.lms.common.seed;

import com.route.lms.common.config.AppProperties;
import com.route.lms.user.entity.Role;
import com.route.lms.user.repository.UserRepository;
import com.route.lms.user.service.UserService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

// the first admin, from ADMIN_EMAIL and ADMIN_PASSWORD
@Slf4j
@Component
@RequiredArgsConstructor
public class AdminBootstrap implements ApplicationRunner {

    private final UserRepository userRepository;
    private final UserService userService;
    private final AppProperties properties;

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
        userService.create("Administrator", admin.email(), admin.password(), null, Role.ADMIN);
        log.info("Created the first admin account");
    }
}
