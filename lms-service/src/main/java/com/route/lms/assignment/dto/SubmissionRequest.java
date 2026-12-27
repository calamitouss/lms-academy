package com.route.lms.assignment.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record SubmissionRequest(@NotBlank @Size(max = 20_000) String content) {
}
