package com.route.lms.common.exception;

import lombok.Getter;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;

/** Every error the API can return, with its HTTP status. */
@Getter
@RequiredArgsConstructor
public enum ErrorCode {
    VALIDATION_FAILED(HttpStatus.BAD_REQUEST),
    MALFORMED_REQUEST(HttpStatus.BAD_REQUEST),

    UNAUTHORIZED(HttpStatus.UNAUTHORIZED),
    INVALID_CREDENTIALS(HttpStatus.UNAUTHORIZED),
    INVALID_REFRESH_TOKEN(HttpStatus.UNAUTHORIZED),

    FORBIDDEN(HttpStatus.FORBIDDEN),
    NOT_ENROLLED(HttpStatus.FORBIDDEN),

    NOT_FOUND(HttpStatus.NOT_FOUND),

    CONFLICT(HttpStatus.CONFLICT),
    EMAIL_ALREADY_EXISTS(HttpStatus.CONFLICT),
    COURSE_TITLE_EXISTS(HttpStatus.CONFLICT),
    COURSE_ARCHIVED(HttpStatus.CONFLICT),
    COURSE_NOT_PUBLISHED(HttpStatus.CONFLICT),
    COURSE_HAS_NO_LESSONS(HttpStatus.CONFLICT),
    INVALID_COURSE_STATE(HttpStatus.CONFLICT),
    DUPLICATE_ORDER_INDEX(HttpStatus.CONFLICT),
    INVALID_STATUS_TRANSITION(HttpStatus.CONFLICT),
    COHORT_NOT_OPEN(HttpStatus.CONFLICT),
    ALREADY_ENROLLED(HttpStatus.CONFLICT),
    COHORT_FULL(HttpStatus.CONFLICT),
    COHORT_NOT_IN_PROGRESS(HttpStatus.CONFLICT),
    COHORT_COMPLETED(HttpStatus.CONFLICT),
    ENROLLMENT_NOT_ACTIVE(HttpStatus.CONFLICT),
    ALREADY_SUBMITTED(HttpStatus.CONFLICT),

    PREREQUISITE_NOT_MET(HttpStatus.UNPROCESSABLE_ENTITY),
    DEADLINE_PASSED(HttpStatus.UNPROCESSABLE_ENTITY),

    RATE_LIMIT_EXCEEDED(HttpStatus.TOO_MANY_REQUESTS),
    INTERNAL_ERROR(HttpStatus.INTERNAL_SERVER_ERROR),
    ASSISTANT_UNAVAILABLE(HttpStatus.SERVICE_UNAVAILABLE);

    private final HttpStatus status;
}
