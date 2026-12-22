package com.example.payment.exception;

import com.example.payment.dto.ApiError;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import java.time.Instant;

@RestControllerAdvice
public class GlobalExceptionHandler {
    @ExceptionHandler(PaymentNotFoundException.class)
    ResponseEntity<ApiError> notFound(PaymentNotFoundException ex) {
        return response(HttpStatus.NOT_FOUND, "PAYMENT_NOT_FOUND", ex.getMessage());
    }

    @ExceptionHandler(PaymentConflictException.class)
    ResponseEntity<ApiError> conflict(PaymentConflictException ex) {
        return response(HttpStatus.CONFLICT, "PAYMENT_CONFLICT", ex.getMessage());
    }

    @ExceptionHandler(PaymentValidationException.class)
    ResponseEntity<ApiError> invalid(PaymentValidationException ex) {
        return response(HttpStatus.BAD_REQUEST, "INVALID_PAYMENT_REQUEST", ex.getMessage());
    }

    @ExceptionHandler(InvalidWebhookSignatureException.class)
    ResponseEntity<ApiError> invalidSignature(InvalidWebhookSignatureException ex) {
        return response(HttpStatus.UNAUTHORIZED, "INVALID_WEBHOOK_SIGNATURE", ex.getMessage());
    }

    @ExceptionHandler(UnauthorizedInternalCallException.class)
    ResponseEntity<ApiError> unauthorizedInternal(UnauthorizedInternalCallException ex) {
        return response(HttpStatus.UNAUTHORIZED, "UNAUTHORIZED_INTERNAL_CALL", ex.getMessage());
    }

    @ExceptionHandler(PaymentGatewayException.class)
    ResponseEntity<ApiError> gateway(PaymentGatewayException ex) {
        return response(HttpStatus.BAD_GATEWAY, "PAYMENT_PROVIDER_ERROR", ex.getMessage());
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    ResponseEntity<ApiError> badPath(MethodArgumentTypeMismatchException ex) {
        return response(HttpStatus.BAD_REQUEST, "INVALID_PARAMETER", "Invalid request parameter");
    }

    @ExceptionHandler(PaymentBadRequestException.class)
    ResponseEntity<ApiError> badRequest(PaymentBadRequestException ex) {
        return response(HttpStatus.BAD_REQUEST, "INVALID_PARAMETER", "Invalid request parameter");
    }

    private ResponseEntity<ApiError> response(HttpStatus status, String code, String msg) {
        return ResponseEntity.status(status)
                .body(new ApiError(Instant.now(), status.value(), code, msg));
    }
}
