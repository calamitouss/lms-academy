package com.route.lms.certificate.dto;

import com.route.lms.certificate.entity.Certificate;
import com.route.lms.enrollment.entity.Enrollment;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record CertificateResponse(String verificationCode, String studentName, String courseTitle,
                                  BigDecimal finalGrade, LocalDateTime issuedAt) {

    public static CertificateResponse from(Certificate certificate) {
        Enrollment enrollment = certificate.getEnrollment();
        return new CertificateResponse(certificate.getVerificationCode(), enrollment.getStudent().getFullName(),
                enrollment.getCohort().getCourse().getTitle(), certificate.getFinalGrade(), certificate.getIssuedAt());
    }
}
