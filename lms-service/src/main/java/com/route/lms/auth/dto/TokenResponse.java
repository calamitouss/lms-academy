package com.route.lms.auth.dto;

import com.fasterxml.jackson.annotation.JsonInclude;

public record TokenResponse(
        String accessToken,
        @JsonInclude(JsonInclude.Include.NON_NULL) String refreshToken,
        String tokenType,
        long expiresIn) {

    @Override
    public String toString() {
        return "TokenResponse[hidden]";
    }
}
