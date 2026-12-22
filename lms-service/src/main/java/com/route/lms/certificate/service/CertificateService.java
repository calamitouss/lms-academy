package com.route.lms.certificate.service;

import com.route.lms.certificate.dto.CertificateResponse;
import com.route.lms.certificate.entity.Certificate;
import com.route.lms.certificate.event.CertificateIssued;
import com.route.lms.certificate.repository.CertificateRepository;
import com.route.lms.common.exception.BusinessException;
import com.route.lms.enrollment.entity.Enrollment;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.time.Clock;
import java.time.LocalDateTime;
import java.util.Locale;

@Service
@RequiredArgsConstructor
public class CertificateService {

    private static final String CHARACTERS = "ABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789";
    private static final int CODE_LENGTH = 8;

    private final CertificateRepository certificateRepository;
    private final ApplicationEventPublisher events;
    private final Clock clock;
    private final SecureRandom random = new SecureRandom();

    /** Joins the transaction of the caller (closing the cohort). */
    @Transactional
    public void issue(Enrollment enrollment) {
        Certificate certificate = certificateRepository.save(Certificate.builder()
                .enrollment(enrollment)
                .verificationCode(newCode())
                .finalGrade(enrollment.getFinalGrade())
                .issuedAt(LocalDateTime.now(clock))
                .build());
        events.publishEvent(new CertificateIssued(enrollment.getStudent().getFullName(),
                enrollment.getCohort().getCourse().getTitle(), certificate.getVerificationCode()));
    }

    @Transactional(readOnly = true)
    public CertificateResponse verify(String code) {
        return certificateRepository.findByVerificationCode(code.toUpperCase(Locale.ROOT))
                .map(CertificateResponse::from)
                .orElseThrow(() -> BusinessException.notFound("Certificate", code));
    }

    /** 36^8 combinations, so a repeated code is very rare. If it happens, try another one. */
    private String newCode() {
        String code;
        do {
            StringBuilder builder = new StringBuilder(CODE_LENGTH);
            for (int i = 0; i < CODE_LENGTH; i++) {
                builder.append(CHARACTERS.charAt(random.nextInt(CHARACTERS.length())));
            }
            code = builder.toString();
        } while (certificateRepository.existsByVerificationCode(code));
        return code;
    }
}
