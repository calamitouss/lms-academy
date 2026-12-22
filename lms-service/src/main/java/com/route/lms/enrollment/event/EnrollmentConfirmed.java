package com.route.lms.enrollment.event;

/** Published after a successful enrollment. */
public record EnrollmentConfirmed(Long enrollmentId, String studentName, String cohortName) {
}
