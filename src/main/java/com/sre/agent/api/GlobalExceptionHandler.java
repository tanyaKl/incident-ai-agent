package com.sre.agent.api;

import com.fasterxml.jackson.annotation.JsonInclude;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Builder;
import lombok.Getter;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/**
 * Centralized error handling for the Incident AI Agent.
 * Ensures that internal technical details (like LLM stack traces) are masked
 * in the API response while being fully logged for diagnostic purposes.
 */
@RestControllerAdvice
@Slf4j
public class GlobalExceptionHandler {

    private static final String STATUS_ERROR = "error";
    private static final String CODE_INTERNAL_ERROR = "INTERNAL_SERVER_ERROR";
    private static final String CODE_BAD_REQUEST = "BAD_REQUEST";
    @Value("${ai.agent.errors.default-message}")
    private String defaultErrorMessage;

    /**
     * Catches all unhandled exceptions, including LLM failures and Step Machine errors.
     */
    @ExceptionHandler(Exception.class)
    public ResponseEntity<ErrorResponse> handleAll(Exception e) {

        log.error("Critical error during agent execution: ", e);

        return ResponseEntity
                .status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(ErrorResponse.builder()
                        .status(STATUS_ERROR)
                        .code(CODE_INTERNAL_ERROR)
                        .message(defaultErrorMessage)
                        .build());
    }

    /**
     * Handles validation errors (e.g. if the user provides empty input).
     */
    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<ErrorResponse> handleValidation(IllegalArgumentException e) {
        log.warn("Input validation failed: {}", e.getMessage());

        return ResponseEntity
                .status(HttpStatus.BAD_REQUEST)
                .body(ErrorResponse.builder()
                        .status(STATUS_ERROR)
                        .code(CODE_BAD_REQUEST)
                        .message(e.getMessage())
                        .build());
    }

    /**
     * Structured API error model.
     */
    @Getter
    @Builder
    @JsonInclude(JsonInclude.Include.NON_NULL)
    @Schema(description = "Standard API error response")
    public static class ErrorResponse {

        @Schema(description = "Error status", example = "error")
        private final String status;

        @Schema(description = "Internal business error code", example = "INTERNAL_SERVER_ERROR")
        private final String code;

        @Schema(description = "Human-readable error message",
                example = "Incident AI Agent is temporarily unavailable. Please try again later.")
        private final String message;
    }
}
