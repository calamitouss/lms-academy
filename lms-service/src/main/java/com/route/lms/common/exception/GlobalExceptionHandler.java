package com.route.lms.common.exception;

import jakarta.servlet.http.HttpServletRequest;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.validation.BindException;
import org.springframework.web.ErrorResponse;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

import java.time.Instant;
import java.util.List;

/** The only place that turns exceptions into HTTP responses. */
@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(BusinessException.class)
    ResponseEntity<ApiError> business(BusinessException ex, HttpServletRequest request) {
        log.info("{} on {}: {}", ex.getCode(), request.getRequestURI(), ex.getMessage());
        return respond(ex.getCode(), ex.getMessage(), request, ex.getFieldErrors());
    }

    /** A request body with invalid fields (@Valid). */
    @ExceptionHandler(BindException.class)
    ResponseEntity<ApiError> invalidBody(BindException ex, HttpServletRequest request) {
        List<ApiError.FieldError> errors = ex.getFieldErrors().stream()
                .map(e -> new ApiError.FieldError(e.getField(), e.getDefaultMessage()))
                .toList();
        return respond(ErrorCode.VALIDATION_FAILED, "Request validation failed", request, errors);
    }

    /** An invalid query parameter, for example size=500. */
    @ExceptionHandler(HandlerMethodValidationException.class)
    ResponseEntity<ApiError> invalidParameter(HandlerMethodValidationException ex, HttpServletRequest request) {
        List<ApiError.FieldError> errors = ex.getParameterValidationResults().stream()
                .flatMap(result -> result.getResolvableErrors().stream()
                        .map(e -> new ApiError.FieldError(
                                result.getMethodParameter().getParameterName(), e.getDefaultMessage())))
                .toList();
        return respond(ErrorCode.VALIDATION_FAILED, "Request validation failed", request, errors);
    }

    @ExceptionHandler({HttpMessageNotReadableException.class, MethodArgumentTypeMismatchException.class})
    ResponseEntity<ApiError> malformed(Exception ex, HttpServletRequest request) {
        return respond(ErrorCode.MALFORMED_REQUEST, "The request has a missing or wrongly typed value", request, List.of());
    }

    /** The same message for a wrong email and a wrong password, so nobody can discover registered emails. */
    @ExceptionHandler(AuthenticationException.class)
    ResponseEntity<ApiError> badCredentials(AuthenticationException ex, HttpServletRequest request) {
        return respond(ErrorCode.INVALID_CREDENTIALS, "Invalid email or password", request, List.of());
    }

    /** Thrown by @PreAuthorize when the role is wrong. */
    @ExceptionHandler(AccessDeniedException.class)
    ResponseEntity<ApiError> accessDenied(AccessDeniedException ex, HttpServletRequest request) {
        return respond(ErrorCode.FORBIDDEN, "You are not allowed to do this", request, List.of());
    }

    /** Two requests inserted the same unique value at the same moment: the database rejected the second. */
    @ExceptionHandler(DataIntegrityViolationException.class)
    ResponseEntity<ApiError> dataConflict(DataIntegrityViolationException ex, HttpServletRequest request) {
        log.warn("Database constraint violated on {}: {}", request.getRequestURI(), ex.getMostSpecificCause().getMessage());
        return respond(ErrorCode.CONFLICT, "The request conflicts with existing data", request, List.of());
    }

    @ExceptionHandler(Exception.class)
    ResponseEntity<ApiError> other(Exception ex, HttpServletRequest request) {
        // Spring's own client errors: unknown URL (404), wrong HTTP method (405), missing parameter (400)...
        if (ex instanceof ErrorResponse springError && springError.getStatusCode().is4xxClientError()) {
            int status = springError.getStatusCode().value();
            ErrorCode code = status == 404 ? ErrorCode.NOT_FOUND : ErrorCode.MALFORMED_REQUEST;
            return ResponseEntity.status(status).body(new ApiError(Instant.now(), status, code.name(),
                    springError.getBody().getDetail(), request.getRequestURI(), List.of()));
        }
        // The details go to the log only, never to the client
        log.error("Unexpected error on {}", request.getRequestURI(), ex);
        return respond(ErrorCode.INTERNAL_ERROR, "Something went wrong, please try again later", request, List.of());
    }

    private ResponseEntity<ApiError> respond(ErrorCode code, String message, HttpServletRequest request,
                                             List<ApiError.FieldError> fieldErrors) {
        return ResponseEntity.status(code.getStatus())
                .body(ApiError.of(code, message, request.getRequestURI(), fieldErrors));
    }
}
