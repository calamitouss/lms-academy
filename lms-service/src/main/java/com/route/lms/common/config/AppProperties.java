package com.route.lms.common.config;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

import java.time.Duration;

/** Our own settings: everything under "app:" in application.yml. A missing secret stops the startup. */
@Validated
@ConfigurationProperties("app")
public record AppProperties(
        @Valid @NotNull Jwt jwt,
        @Valid @NotNull Cors cors,
        @NotNull Admin admin,
        @Valid @NotNull Assistant assistant,
        @NotNull Duration courseCacheTtl,
        @NotNull Duration slowMethodThreshold) {

    public record Jwt(@NotBlank String secret, @NotNull Duration accessTokenTtl, @NotNull Duration refreshTokenTtl) {
    }

    public record Cors(@NotBlank String allowedOrigin) {
    }

    public record Admin(String email, String password) {
    }

    public record Assistant(@NotBlank String baseUrl, @NotBlank String internalKey, @NotNull Duration timeout,
                            @Positive int maxParallelCalls, @Positive int questionsPerHour) {
    }
}
