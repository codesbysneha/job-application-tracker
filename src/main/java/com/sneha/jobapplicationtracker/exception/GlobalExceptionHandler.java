
package com.sneha.jobapplicationtracker.exception;

import org.springframework.web.ErrorResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;

import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.util.LinkedHashMap;
import java.util.Map;

@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger logger =
            LoggerFactory.getLogger(GlobalExceptionHandler.class);

    // HANDLE VALIDATION ERRORS
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<Map<String, Object>> handleValidationErrors(
            MethodArgumentNotValidException exception) {

        Map<String, String> fieldErrors = new LinkedHashMap<>();

        exception.getBindingResult().getFieldErrors().forEach(error ->
                fieldErrors.put(
                        error.getField(),
                        error.getDefaultMessage()
                )
        );

        Map<String, Object> response = new LinkedHashMap<>();
        response.put("error", "Validation failed");
        response.put("errors", fieldErrors);

        return ResponseEntity.badRequest().body(response);
    }

    // HANDLE INVALID JSON, DATE AND ENUM VALUES
    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<Map<String, String>> handleInvalidRequestBody(
            HttpMessageNotReadableException exception) {

        Map<String, String> error = new LinkedHashMap<>();

        error.put(
                "error",
                "Invalid request body. Check your JSON format, dates and enum values."
        );

        return ResponseEntity.badRequest().body(error);
    }

    // HANDLE MISSING REQUEST PARAMETERS
    @ExceptionHandler(MissingServletRequestParameterException.class)
    public ResponseEntity<Map<String, String>> handleMissingParameters(
            MissingServletRequestParameterException exception) {

        Map<String, String> error = new LinkedHashMap<>();

        error.put(
                "error",
                "Required parameter is missing: " + exception.getParameterName()
        );

        return ResponseEntity.badRequest().body(error);
    }

    // HANDLE INVALID PARAMETER TYPES
    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<Map<String, String>> handleTypeMismatch(
            MethodArgumentTypeMismatchException exception) {

        Map<String, String> error = new LinkedHashMap<>();

        error.put(
                "error",
                "Invalid value provided for parameter: " + exception.getName()
        );

        return ResponseEntity.badRequest().body(error);
    }

    // HANDLE MISSING RECORDS
    @ExceptionHandler(ResourceNotFoundException.class)
    public ResponseEntity<Map<String, String>> handleNotFound(
            ResourceNotFoundException exception) {

        Map<String, String> error = new LinkedHashMap<>();
        error.put("error", exception.getMessage());

        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(error);
    }

    // HANDLE CONFLICTS (for example a duplicate email)
    @ExceptionHandler(ConflictException.class)
    public ResponseEntity<Map<String, String>> handleConflict(
            ConflictException exception) {

        Map<String, String> error = new LinkedHashMap<>();
        error.put("error", exception.getMessage());

        return ResponseEntity.status(HttpStatus.CONFLICT).body(error);
    }

    // HANDLE FAILED LOGINS
    @ExceptionHandler(AuthenticationFailedException.class)
    public ResponseEntity<Map<String, String>> handleAuthenticationFailed(
            AuthenticationFailedException exception) {

        Map<String, String> error = new LinkedHashMap<>();
        error.put("error", exception.getMessage());

        return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(error);
    }

    // HANDLE INVALID REQUESTS
    @ExceptionHandler(BadRequestException.class)
    public ResponseEntity<Map<String, String>> handleBadRequest(
            BadRequestException exception) {

        Map<String, String> error = new LinkedHashMap<>();
        error.put("error", exception.getMessage());

        return ResponseEntity.badRequest().body(error);
    }

    // HANDLE TOO MANY LOGIN / REGISTRATION ATTEMPTS
    @ExceptionHandler(TooManyRequestsException.class)
    public ResponseEntity<Map<String, String>> handleTooManyRequests(
            TooManyRequestsException exception) {

        Map<String, String> error = new LinkedHashMap<>();
        error.put("error", exception.getMessage());

        return ResponseEntity
                .status(HttpStatus.TOO_MANY_REQUESTS)
                .header("Retry-After",
                        String.valueOf(exception.getRetryAfterSeconds()))
                .body(error);
    }

    // HANDLE UNEXPECTED ERRORS
    @ExceptionHandler(Exception.class)
    public ResponseEntity<Map<String, String>> handleGeneralException(
            Exception exception) {

        Map<String, String> error = new LinkedHashMap<>();

        // Preserve Spring's original HTTP error status.
        if (exception instanceof ErrorResponse errorResponse) {

            String detail = errorResponse.getBody().getDetail();

            error.put("error", detail != null ? detail : "Request failed.");

            return ResponseEntity
                    .status(errorResponse.getStatusCode())
                    .body(error);
        }

        // Log genuine unexpected application errors.
        logger.error("Unexpected application error", exception);

        error.put(
                "error",
                "An unexpected server error occurred. Please try again later."
        );

        return ResponseEntity
                .status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(error);
    }
}
