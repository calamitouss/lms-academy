package com.route.lms.user.dto;

import com.route.lms.common.validation.EgyptianMobile;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record UpdateProfileRequest(
        @NotBlank @Size(min = 3, max = 100)
        @Pattern(regexp = CreateUserRequest.NAME, message = CreateUserRequest.NAME_MESSAGE) String fullName,
        @EgyptianMobile String phone) {
}
