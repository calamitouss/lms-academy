package com.route.lms.user.service;

import com.route.lms.common.config.CacheConfig;
import com.route.lms.common.exception.BusinessException;
import com.route.lms.common.exception.ErrorCode;
import com.route.lms.user.dto.CreateUserRequest;
import com.route.lms.user.dto.UpdateProfileRequest;
import com.route.lms.user.dto.UserResponse;
import com.route.lms.user.entity.Role;
import com.route.lms.user.entity.User;
import com.route.lms.user.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Locale;

@Service
@RequiredArgsConstructor
public class UserService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final Clock clock;

    @Transactional
    public UserResponse registerStudent(CreateUserRequest request) {
        return create(request, Role.STUDENT);
    }

    @Transactional
    public UserResponse createInstructor(CreateUserRequest request) {
        return create(request, Role.INSTRUCTOR);
    }

    @Transactional(readOnly = true)
    public List<UserResponse> listInstructors() {
        return userRepository.findByRoleOrderByFullName(Role.INSTRUCTOR).stream().map(UserResponse::from).toList();
    }

    @Transactional(readOnly = true)
    public UserResponse getProfile(Long userId) {
        return userRepository.findById(userId).map(UserResponse::from)
                .orElseThrow(() -> BusinessException.notFound("User", userId));
    }

    // cached courses contain the name of the instructor
    @Transactional
    @CacheEvict(cacheNames = CacheConfig.COURSES, allEntries = true)
    public UserResponse updateProfile(Long userId, UpdateProfileRequest request) {
        User user = userRepository.findById(userId).orElseThrow(() -> BusinessException.notFound("User", userId));
        user.setFullName(request.fullName().trim());
        user.setPhone(request.phone());
        return UserResponse.from(user);
    }

    public static String normalizeEmail(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }

    @Transactional
    public User create(String fullName, String email, String password, String phone, Role role) {
        if (!password.matches(CreateUserRequest.PASSWORD)) {
            throw new IllegalArgumentException("The password of " + email + " " + CreateUserRequest.PASSWORD_MESSAGE);
        }
        String normalized = normalizeEmail(email);
        if (userRepository.existsByEmail(normalized)) {
            throw new BusinessException(ErrorCode.EMAIL_ALREADY_EXISTS, "This email is already registered");
        }
        return userRepository.save(User.builder()
                .fullName(fullName.trim())
                .email(normalized)
                .password(passwordEncoder.encode(password))
                .phone(phone)
                .role(role)
                .createdAt(LocalDateTime.now(clock))
                .build());
    }

    private UserResponse create(CreateUserRequest request, Role role) {
        return UserResponse.from(create(request.fullName(), request.email(), request.password(), request.phone(), role));
    }
}
