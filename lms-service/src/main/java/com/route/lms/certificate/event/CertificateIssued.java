package com.route.lms.certificate.event;

/** Published once for every new certificate. */
public record CertificateIssued(String studentName, String courseTitle, String verificationCode) {
}
