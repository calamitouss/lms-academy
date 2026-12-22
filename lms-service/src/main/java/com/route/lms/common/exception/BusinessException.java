package com.route.lms.common.exception;

import lombok.Getter;

import java.util.List;

/** Thrown by services when a business rule fails. GlobalExceptionHandler turns it into JSON. */
@Getter
public class BusinessException extends RuntimeException {

    private final ErrorCode code;
    private final transient List<ApiError.FieldError> fieldErrors;

    public BusinessException(ErrorCode code, String message) {
        this(code, message, List.of());
    }

    private BusinessException(ErrorCode code, String message, List<ApiError.FieldError> fieldErrors) {
        super(message);
        this.code = code;
        this.fieldErrors = fieldErrors;
    }

    public static BusinessException notFound(String what, Object id) {
        return new BusinessException(ErrorCode.NOT_FOUND, what + " " + id + " was not found");
    }

    public static BusinessException forbidden(String message) {
        return new BusinessException(ErrorCode.FORBIDDEN, message);
    }

    /** For input that can only be checked with data from the database. */
    public static BusinessException invalidField(String field, String message) {
        return new BusinessException(ErrorCode.VALIDATION_FAILED, "Request validation failed",
                List.of(new ApiError.FieldError(field, message)));
    }
}
