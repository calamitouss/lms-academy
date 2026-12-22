package com.route.lms.user.dto;

import com.route.lms.common.validation.EgyptianMobile;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/** Used by students to register and by the admin to create an instructor. The role is never accepted from outside. */
public record CreateUserRequest(
        @NotBlank @Size(min = 3, max = 100) String fullName,
        @NotBlank @Email @Size(max = 255) String email,
        // Printable ASCII only, up to 72 characters: BCrypt cannot hash more than 72 bytes
        @NotBlank
        @Pattern(regexp = "^(?=.*[A-Za-z])(?=.*[0-9])[ -~]{8,72}$",
                message = "must be 8-72 characters with at least one letter and one digit")
        String password,
        @EgyptianMobile String phone) {

    /** Records print all their fields: hide the password in case the object is ever logged. */
    @Override
    public String toString() {
        return "CreateUserRequest[email=" + email + "]";
    }
}
