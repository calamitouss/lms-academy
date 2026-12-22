package com.route.lms.enrollment.dto;

import com.route.lms.enrollment.entity.Enrollment;
import com.route.lms.enrollment.entity.EnrollmentStatus;

import java.time.LocalDateTime;

public record EnrollmentResponse(Long id, Long cohortId, String cohortName, String courseTitle,
                                 EnrollmentStatus status, LocalDateTime enrolledAt) {

    public static EnrollmentResponse from(Enrollment e) {
        return new EnrollmentResponse(e.getId(), e.getCohort().getId(), e.getCohort().getName(),
                e.getCohort().getCourse().getTitle(), e.getStatus(), e.getEnrolledAt());
    }
}
