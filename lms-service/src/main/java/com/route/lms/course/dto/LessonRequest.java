package com.route.lms.course.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record LessonRequest(
        @NotBlank @Size(max = 200) String title,
        @NotBlank @Size(max = 50_000) String content,
        @NotNull @Min(1) @Max(1000) Integer orderIndex,
        @NotNull @Min(1) @Max(999) Integer durationMinutes) {
}
