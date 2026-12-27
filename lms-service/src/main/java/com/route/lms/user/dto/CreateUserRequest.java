package com.route.lms.user.dto;

import com.route.lms.common.validation.EgyptianMobile;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record CreateUserRequest(
        @NotBlank @Size(min = 3, max = 100) @Pattern(regexp = NAME, message = NAME_MESSAGE) String fullName,
        @NotBlank @Email(regexp = ".+@.+\\..+") @Size(max = 255) String email,
        @NotBlank @Pattern(regexp = PASSWORD, message = PASSWORD_MESSAGE) String password,
        @EgyptianMobile String phone) {

    // letters of any language, no digits, links or HTML
    public static final String NAME = "\\p{L}[\\p{L}\\p{M} .'’-]*";
    public static final String NAME_MESSAGE = "may only contain letters, spaces, dots, hyphens and apostrophes";

    // BCrypt only reads the first 72 bytes
    public static final String PASSWORD = "^(?=.*[A-Za-z])(?=.*[0-9])[ -~]{8,72}$";
    public static final String PASSWORD_MESSAGE = "must be 8-72 characters with at least one letter and one digit";

    // keeps the password out of the logs
    @Override
    public String toString() {
        return "CreateUserRequest[email=" + email + "]";
    }
}
