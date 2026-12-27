package com.route.lms.user.controller;

import com.route.lms.common.security.AuthUser;
import com.route.lms.user.dto.CreateUserRequest;
import com.route.lms.user.dto.UpdateProfileRequest;
import com.route.lms.user.dto.UserResponse;
import com.route.lms.user.service.UserService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
public class UserController {

    private final UserService userService;

    @GetMapping("/users/me")
    public UserResponse me(@AuthenticationPrincipal AuthUser user) {
        return userService.getProfile(user.id());
    }

    @PutMapping("/users/me")
    public UserResponse updateMe(@Valid @RequestBody UpdateProfileRequest request,
                                 @AuthenticationPrincipal AuthUser user) {
        return userService.updateProfile(user.id(), request);
    }

    @PostMapping("/admin/users")
    @PreAuthorize("hasRole('ADMIN')")
    @ResponseStatus(HttpStatus.CREATED)
    public UserResponse createInstructor(@Valid @RequestBody CreateUserRequest request) {
        return userService.createInstructor(request);
    }

    @GetMapping("/admin/instructors")
    @PreAuthorize("hasRole('ADMIN')")
    public List<UserResponse> listInstructors() {
        return userService.listInstructors();
    }
}
