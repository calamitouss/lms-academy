package com.route.lms.enrollment.dto;

import com.route.lms.enrollment.entity.EnrollmentStatus;

import java.math.BigDecimal;

/** certificateCode is empty unless the student passed. */
public record MyEnrollmentResponse(Long id, Long cohortId, String courseTitle, String cohortName,
                                   EnrollmentStatus status, int progressPercent, BigDecimal finalGrade,
                                   String certificateCode) {
}
