package com.route.lms.enrollment.event;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

/** Observer pattern: EnrollmentService does not know this class exists. */
@Slf4j
@Component
public class EnrollmentEventListener {

    /** AFTER_COMMIT: no welcome message if the enrollment was rolled back. */
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void welcome(EnrollmentConfirmed event) {
        log.info("Welcome {}! You joined {}", event.studentName(), event.cohortName());
    }
}
