package com.example.auth_service.domain.model.token.valueobject;

import lombok.Value;

import java.util.UUID;

/**
 * Value Object representing Token Value (the actual token string)
 */
@Value
public class TokenValue {

    String value;

    private TokenValue(String value) {
        if (value == null || value.trim().isEmpty()) {
            throw new IllegalArgumentException("Token value cannot be null or empty");
        }
        this.value = value.trim();
    }

    public static TokenValue of(String value) {
        return new TokenValue(value);
    }

    /**
     * Generate a new random token value
     */
    public static TokenValue generate() {
        return new TokenValue(UUID.randomUUID().toString());
    }

    @Override
    public String toString() {
        // Don't expose the full token in toString for security
        return "TokenValue{" + value.substring(0, Math.min(8, value.length())) + "...}";
    }
}
