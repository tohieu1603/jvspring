package com.microservices.common.exception;

import lombok.Getter;
import org.springframework.http.HttpStatus;

@Getter
public enum ErrorCode {
    // General errors (1xxx)
    INTERNAL_SERVER_ERROR(1000, "Internal server error", HttpStatus.INTERNAL_SERVER_ERROR),
    INVALID_REQUEST(1001, "Invalid request", HttpStatus.BAD_REQUEST),
    RESOURCE_NOT_FOUND(1002, "Resource not found", HttpStatus.NOT_FOUND),
    VALIDATION_ERROR(1003, "Validation error", HttpStatus.BAD_REQUEST),
    RESOURCE_ALREADY_EXISTS(1004, "Resource already exists", HttpStatus.CONFLICT),

    // Authentication errors (2xxx)
    UNAUTHORIZED(2000, "Unauthorized", HttpStatus.UNAUTHORIZED),
    INVALID_CREDENTIALS(2001, "Invalid credentials", HttpStatus.UNAUTHORIZED),
    TOKEN_EXPIRED(2002, "Token expired", HttpStatus.UNAUTHORIZED),
    TOKEN_INVALID(2003, "Token invalid", HttpStatus.UNAUTHORIZED),
    ACCESS_DENIED(2004, "Access denied", HttpStatus.FORBIDDEN),

    // Business logic errors (3xxx)
    USER_ALREADY_EXISTS(3000, "User already exists", HttpStatus.CONFLICT),
    USER_NOT_FOUND(3001, "User not found", HttpStatus.NOT_FOUND),
    PRODUCT_NOT_FOUND(3002, "Product not found", HttpStatus.NOT_FOUND),
    INSUFFICIENT_STOCK(3003, "Insufficient stock", HttpStatus.BAD_REQUEST),

    // External service errors (4xxx)
    SERVICE_UNAVAILABLE(4000, "Service unavailable", HttpStatus.SERVICE_UNAVAILABLE),
    EXTERNAL_API_ERROR(4001, "External API error", HttpStatus.BAD_GATEWAY);

    private final int code;
    private final String message;
    private final HttpStatus httpStatus;

    ErrorCode(int code, String message, HttpStatus httpStatus) {
        this.code = code;
        this.message = message;
        this.httpStatus = httpStatus;
    }
}
