package com.route.lms.enrollment.dto;

import com.route.lms.enrollment.entity.EnrollmentStatus;

import java.math.BigDecimal;
import java.util.List;

public record MyEnrollmentResponse(Long id, Long cohortId, Long courseId, String courseTitle, String cohortName,
                                   EnrollmentStatus status, int progressPercent, List<Long> completedLessonIds,
                                   BigDecimal finalGrade, String certificateCode) {
}
