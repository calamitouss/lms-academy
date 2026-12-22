package com.route.lms.auth.service;

import com.route.lms.auth.entity.RefreshToken;
import com.route.lms.auth.repository.RefreshTokenRepository;
import com.route.lms.common.config.AppProperties;
import com.route.lms.common.exception.BusinessException;
import com.route.lms.common.exception.ErrorCode;
import com.route.lms.user.entity.User;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Clock;
import java.time.LocalDateTime;
import java.util.Base64;
import java.util.HexFormat;

/** Refresh tokens are long random texts. Only their SHA-256 is saved, so a stolen database gives no usable tokens. */
@Service
@RequiredArgsConstructor
public class RefreshTokenService {

    private final RefreshTokenRepository repository;
    private final AppProperties properties;
    private final Clock clock;
    private final SecureRandom random = new SecureRandom();

    @Transactional
    public String create(User user) {
        byte[] bytes = new byte[32];
        random.nextBytes(bytes);
        String token = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
        repository.save(RefreshToken.builder()
                .token(hash(token))
                .user(user)
                .expiresAt(LocalDateTime.now(clock).plus(properties.jwt().refreshTokenTtl()))
                .build());
        return token;
    }

    /** Returns the owner, or 401 if the token is unknown, revoked or expired. */
    @Transactional(readOnly = true)
    public User requireValid(String token) {
        return repository.findByToken(hash(token))
                .filter(t -> !t.isRevoked())
                .filter(t -> t.getExpiresAt().isAfter(LocalDateTime.now(clock)))
                .map(RefreshToken::getUser)
                .orElseThrow(() -> new BusinessException(ErrorCode.INVALID_REFRESH_TOKEN,
                        "The refresh token is invalid or expired, please log in again"));
    }

    /** Does nothing if the token is unknown or belongs to somebody else. */
    @Transactional
    public void revoke(String token, Long userId) {
        repository.findByToken(hash(token))
                .filter(t -> t.getUser().getId().equals(userId))
                .ifPresent(t -> t.setRevoked(true));
    }

    static String hash(String token) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256").digest(token.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e); // every Java has SHA-256
        }
    }
}
