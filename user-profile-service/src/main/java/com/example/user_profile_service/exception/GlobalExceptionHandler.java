package com.example.user_profile_service.exception;

import com.microservices.common.exception.ErrorCode;
import com.microservices.common.exception.ErrorResponse;
import com.microservices.common.exception.ResourceNotFoundException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import jakarta.servlet.http.HttpServletRequest;
import java.util.UUID;

@RestControllerAdvice
@Order(1)
public class GlobalExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    @ExceptionHandler({ProfileNotFoundException.class, AddressNotFoundException.class})
    public ResponseEntity<ErrorResponse> handleNotFound(ResourceNotFoundException ex) {
        String traceId = traceId();
        log.error("Resource not found. TraceId: {}, Message: {}", traceId, ex.getMessage());
        ErrorResponse body = ErrorResponse.of(ErrorCode.RESOURCE_NOT_FOUND, ex.getMessage(), path(), traceId);
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(body);
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<ErrorResponse> handleIllegalArgument(IllegalArgumentException ex) {
        String traceId = traceId();
        log.error("Illegal argument. TraceId: {}, Message: {}", traceId, ex.getMessage());
        ErrorResponse body = ErrorResponse.of(ErrorCode.VALIDATION_ERROR, ex.getMessage(), path(), traceId);
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(body);
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ErrorResponse> handleGeneric(Exception ex) {
        String traceId = traceId();
        log.error("Unexpected exception. TraceId: {}", traceId, ex);
        ErrorResponse body = ErrorResponse.of(
                ErrorCode.INTERNAL_SERVER_ERROR,
                "An unexpected error occurred. TraceId: " + traceId,
                path(),
                traceId
        );
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(body);
    }

    private String traceId() {
        return UUID.randomUUID().toString();
    }

    private String path() {
        ServletRequestAttributes attrs = (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
        if (attrs != null) {
            HttpServletRequest req = attrs.getRequest();
            return req.getRequestURI();
        }
        return "unknown";
    }
}
