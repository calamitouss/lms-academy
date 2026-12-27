package com.route.lms.auth.dto;

import com.route.lms.user.dto.CreateUserRequest;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record ChangePasswordRequest(
        @NotBlank @Size(max = 100) String currentPassword,
        @NotBlank @Pattern(regexp = CreateUserRequest.PASSWORD, message = CreateUserRequest.PASSWORD_MESSAGE)
        String newPassword) {

    // keeps the passwords out of the logs
    @Override
    public String toString() {
        return "ChangePasswordRequest[]";
    }
}
