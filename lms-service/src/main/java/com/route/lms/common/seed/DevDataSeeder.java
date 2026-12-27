package com.route.lms.common.seed;

import com.route.lms.user.entity.Role;
import com.route.lms.user.repository.UserRepository;
import com.route.lms.user.service.UserService;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

// sample accounts, only for development
@Component
@Profile("dev")
@RequiredArgsConstructor
public class DevDataSeeder {

    static final String PASSWORD = "Password123";

    private final UserRepository userRepository;
    private final UserService userService;

    @PostConstruct
    void seed() {
        if (userRepository.count() > 0) {
            return;
        }
        add("Admin User", "admin@route.com", Role.ADMIN);
        add("Omar Hany", "omar@route.com", Role.INSTRUCTOR);
        add("Sara Nabil", "sara@route.com", Role.INSTRUCTOR);
        add("Mona Adel", "mona@student.com", Role.STUDENT);
        add("Ali Samir", "ali@student.com", Role.STUDENT);
        add("Nour Tarek", "nour@student.com", Role.STUDENT);
        add("Youssef Magdy", "youssef@student.com", Role.STUDENT);
        add("Hana Fathy", "hana@student.com", Role.STUDENT);
    }

    private void add(String name, String email, Role role) {
        userService.create(name, email, PASSWORD, "01012345678", role);
    }
}
