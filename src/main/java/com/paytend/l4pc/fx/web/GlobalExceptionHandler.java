package com.paytend.l4pc.fx.web;

import com.paytend.l4pc.fx.api.ErrorResponse;
import com.paytend.l4pc.fx.domain.ApiException;
import jakarta.servlet.http.HttpServletRequest;
import org.slf4j.MDC;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.FieldError;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.util.stream.Collectors;

/**
 * Global exception handler — error codes aligned with spec v2.0 contract.
 * All error codes use FX_ prefix. Response envelope includes trace.
 */
@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(ApiException.class)
    public ResponseEntity<ErrorResponse> handleApiException(ApiException exception, HttpServletRequest request) {
        HttpStatus status = switch (exception.getCode()) {
            // 404
            case "FX_POLICY_NOT_FOUND", "FX_QUOTE_NOT_FOUND", "FX_KILL_SWITCH_NOT_FOUND",
                 "FX_PAIR_NOT_COVERED", "FX_TIER_NOT_COVERED" ->
                    HttpStatus.NOT_FOUND;
            // 409
            case "FX_VERSION_CONFLICT" -> HttpStatus.CONFLICT;
            // 403
            case "FX_FORBIDDEN" -> HttpStatus.FORBIDDEN;
            // 422
            case "FX_APPROVAL_REQUIRED", "FX_POLICY_NOT_ACTIVE",
                 "FX_QUOTE_REVOKED", "FX_QUOTE_AMOUNT_MISMATCH", "FX_QUOTE_EXPIRED",
                 "FX_INVALID_TIER_CONFIG" ->
                    HttpStatus.UNPROCESSABLE_ENTITY;
            // 503
            case "FX_KILL_SWITCH_ON", "FX_GUARDRAIL_BLOCKED",
                 "FX_RATE_SOURCE_UNAVAILABLE", "FX_RATE_STALE", "FX_RATE_INVALID",
                 "FX_REFERENCE_MISMATCH",
                 "FX_INSUFFICIENT_RATE_SOURCES", "FX_ALL_SOURCES_OUTLIER",
                 "FX_BLACK_SWAN_TRIGGERED", "FX_GUARDRAIL_BREACHED",
                 "FX_KILL_SWITCH_ACTIVE" ->
                    HttpStatus.SERVICE_UNAVAILABLE;
            // 400 (validation / input)
            case "FX_UNSUPPORTED_CURRENCY", "FX_INVALID_AMOUNT",
                 "FX_INVALID_SCENARIO", "FX_INVALID_SIDE",
                 "FX_INVALID_REQUEST" ->
                    HttpStatus.BAD_REQUEST;
            default -> HttpStatus.BAD_REQUEST;
        };
        return ResponseEntity.status(status)
                .body(ErrorResponse.of(exception.getCode(), status.value(),
                        exception.getMessage(), resolveTraceId(request)));
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ErrorResponse> handleValidationException(
            MethodArgumentNotValidException exception, HttpServletRequest request) {
        String message = exception.getBindingResult().getFieldErrors().stream()
                .map(FieldError::getField)
                .distinct()
                .collect(Collectors.joining(", "));
        String detail = message.isBlank() ? "request validation failed" : "request validation failed for: " + message;
        return ResponseEntity.badRequest()
                .body(ErrorResponse.of("FX_INVALID_REQUEST", 400, detail, resolveTraceId(request)));
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ErrorResponse> handleUnreadableMessage(
            HttpMessageNotReadableException exception, HttpServletRequest request) {
        return ResponseEntity.badRequest()
                .body(ErrorResponse.of("FX_INVALID_REQUEST", 400,
                        "request body is malformed", resolveTraceId(request)));
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ErrorResponse> handleUnexpectedException(Exception exception, HttpServletRequest request) {
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(ErrorResponse.of("FX_INTERNAL_ERROR", 500,
                        "unexpected error while handling " + request.getRequestURI(),
                        resolveTraceId(request)));
    }

    private String resolveTraceId(HttpServletRequest request) {
        String traceId = MDC.get("traceId");
        if (traceId != null) return traceId;
        traceId = request.getHeader("X-Trace-Id");
        if (traceId != null) return traceId;
        return request.getHeader("X-Request-Id");
    }
}
