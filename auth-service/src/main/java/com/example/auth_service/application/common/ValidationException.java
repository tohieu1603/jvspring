package com.example.auth_service.application.common;

import java.util.HashMap;
import java.util.Map;

/**
 * Exception for validation errors
 */
public class ValidationException extends RuntimeException {

    private final Map<String, String> errors;

    public ValidationException(String message) {
        super(message);
        this.errors = new HashMap<>();
    }

    public ValidationException(String message, Map<String, String> errors) {
        super(message);
        this.errors = errors;
    }

    public Map<String, String> getErrors() {
        return errors;
    }

    public void addError(String field, String error) {
        this.errors.put(field, error);
    }

    public boolean hasErrors() {
        return !errors.isEmpty();
    }
}
