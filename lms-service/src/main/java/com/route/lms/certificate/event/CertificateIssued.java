package com.route.lms.certificate.event;

public record CertificateIssued(String studentName, String courseTitle, String verificationCode) {
}
