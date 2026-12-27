package com.route.lms.auth.controller;

import com.route.lms.auth.dto.ChangePasswordRequest;
import com.route.lms.auth.dto.LoginRequest;
import com.route.lms.auth.dto.RefreshTokenRequest;
import com.route.lms.auth.dto.TokenResponse;
import com.route.lms.auth.service.AuthService;
import com.route.lms.common.security.AuthUser;
import com.route.lms.user.dto.CreateUserRequest;
import com.route.lms.user.dto.UserResponse;
import com.route.lms.user.service.UserService;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;
    private final UserService userService;

    @PostMapping("/register")
    @SecurityRequirements
    @ResponseStatus(HttpStatus.CREATED)
    public UserResponse register(@Valid @RequestBody CreateUserRequest request) {
        return userService.registerStudent(request);
    }

    @PostMapping("/login")
    @SecurityRequirements
    public TokenResponse login(@Valid @RequestBody LoginRequest request, HttpServletRequest http) {
        return authService.login(request, http.getRemoteAddr());
    }

    @PostMapping("/refresh")
    @SecurityRequirements
    public TokenResponse refresh(@Valid @RequestBody RefreshTokenRequest request) {
        return authService.refresh(request.refreshToken());
    }

    @PutMapping("/password")
    public TokenResponse changePassword(@Valid @RequestBody ChangePasswordRequest request,
                                        @AuthenticationPrincipal AuthUser user) {
        return authService.changePassword(request, user);
    }

    @PostMapping("/logout")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void logout(@Valid @RequestBody RefreshTokenRequest request, @AuthenticationPrincipal AuthUser user) {
        authService.logout(request.refreshToken(), user);
    }
}
