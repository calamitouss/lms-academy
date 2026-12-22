package com.route.lms.auth.dto;

import jakarta.validation.constraints.NotBlank;

/** Body of refresh and logout. */
public record RefreshTokenRequest(@NotBlank String refreshToken) {

    @Override
    public String toString() {
        return "RefreshTokenRequest[hidden]";
    }
}
