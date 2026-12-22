package com.route.lms.certificate.event;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

@Slf4j
@Component
public class CertificateEventListener {

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void log(CertificateIssued event) {
        log.info("Certificate {} issued to {} for {}",
                event.verificationCode(), event.studentName(), event.courseTitle());
    }
}
