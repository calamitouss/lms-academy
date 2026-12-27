package com.route.lms.enrollment.event;

public record EnrollmentConfirmed(Long enrollmentId, String studentName, String cohortName) {
}
