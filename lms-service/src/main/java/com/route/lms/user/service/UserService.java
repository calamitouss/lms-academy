package com.route.lms.user.service;

import com.route.lms.common.exception.BusinessException;
import com.route.lms.common.exception.ErrorCode;
import com.route.lms.user.dto.CreateUserRequest;
import com.route.lms.user.dto.UserResponse;
import com.route.lms.user.entity.Role;
import com.route.lms.user.entity.User;
import com.route.lms.user.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.Locale;

@Service
@RequiredArgsConstructor
public class UserService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final Clock clock;

    @Transactional
    public UserResponse registerStudent(CreateUserRequest request) {
        return UserResponse.from(create(request, Role.STUDENT));
    }

    @Transactional
    public UserResponse createInstructor(CreateUserRequest request) {
        return UserResponse.from(create(request, Role.INSTRUCTOR));
    }

    @Transactional(readOnly = true)
    public UserResponse getProfile(Long userId) {
        return userRepository.findById(userId).map(UserResponse::from)
                .orElseThrow(() -> BusinessException.notFound("User", userId));
    }

    /** Emails are stored in lower case, so Mona@x.com and mona@x.com are the same account. */
    public static String normalizeEmail(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }

    private User create(CreateUserRequest request, Role role) {
        String email = normalizeEmail(request.email());
        if (userRepository.existsByEmail(email)) {
            throw new BusinessException(ErrorCode.EMAIL_ALREADY_EXISTS, "This email is already registered");
        }
        return userRepository.save(User.builder()
                .fullName(request.fullName())
                .email(email)
                .password(passwordEncoder.encode(request.password()))
                .phone(request.phone())
                .role(role)
                .createdAt(LocalDateTime.now(clock))
                .build());
    }
}
