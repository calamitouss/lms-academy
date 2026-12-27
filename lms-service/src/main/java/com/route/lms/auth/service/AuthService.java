package com.route.lms.auth.service;

import com.route.lms.auth.dto.ChangePasswordRequest;
import com.route.lms.auth.dto.LoginRequest;
import com.route.lms.auth.dto.TokenResponse;
import com.route.lms.common.exception.BusinessException;
import com.route.lms.common.exception.ErrorCode;
import com.route.lms.common.security.AuthUser;
import com.route.lms.common.security.JwtService;
import com.route.lms.user.entity.User;
import com.route.lms.user.repository.UserRepository;
import com.route.lms.user.service.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class AuthService {

    private final AuthenticationManager authenticationManager;
    private final UserRepository userRepository;
    private final JwtService jwtService;
    private final RefreshTokenService refreshTokenService;
    private final PasswordEncoder passwordEncoder;
    private final LoginLimiter loginLimiter;

    @Transactional
    public TokenResponse login(LoginRequest request, String address) {
        String email = UserService.normalizeEmail(request.email());
        loginLimiter.attempt(email, address);
        authenticationManager.authenticate(new UsernamePasswordAuthenticationToken(email, request.password()));
        loginLimiter.succeeded(email, address);
        User user = userRepository.findByEmail(email).orElseThrow();
        return tokens(user, refreshTokenService.create(user));
    }

    public TokenResponse refresh(String refreshToken) {
        return tokens(refreshTokenService.requireValid(refreshToken), null);
    }

    public void logout(String refreshToken, AuthUser user) {
        refreshTokenService.revoke(refreshToken, user.id());
    }

    @Transactional
    public TokenResponse changePassword(ChangePasswordRequest request, AuthUser authUser) {
        User user = userRepository.findById(authUser.id())
                .orElseThrow(() -> BusinessException.notFound("User", authUser.id()));
        loginLimiter.attempt(user.getEmail(), "change password");
        if (!passwordEncoder.matches(request.currentPassword(), user.getPassword())) {
            // not 401, or the website would try to refresh the token
            throw new BusinessException(ErrorCode.WRONG_PASSWORD, "The current password is wrong");
        }
        loginLimiter.succeeded(user.getEmail(), "change password");
        user.setPassword(passwordEncoder.encode(request.newPassword()));
        refreshTokenService.revokeAll(user.getId());
        return tokens(user, refreshTokenService.create(user));
    }

    private TokenResponse tokens(User user, String refreshToken) {
        String accessToken = jwtService.createAccessToken(new AuthUser(user.getId(), user.getEmail(), user.getRole()));
        return new TokenResponse(accessToken, refreshToken, "Bearer", jwtService.accessTokenSeconds());
    }
}
