package com.example.auth_service.domain.model.user.valueobject;

import lombok.Value;

import java.util.regex.Pattern;

/**
 * Value Object representing Username
 * Ensures username format and length validation
 */
@Value
public class Username {

    private static final int MIN_LENGTH = 3;
    private static final int MAX_LENGTH = 50;
    private static final Pattern USERNAME_PATTERN = Pattern.compile("^[a-zA-Z0-9_-]+$");

    String value;

    private Username(String value) {
        if (value == null || value.trim().isEmpty()) {
            throw new IllegalArgumentException("Username cannot be null or empty");
        }

        String trimmedValue = value.trim();

        if (trimmedValue.length() < MIN_LENGTH) {
            throw new IllegalArgumentException(
                "Username must be at least " + MIN_LENGTH + " characters long"
            );
        }

        if (trimmedValue.length() > MAX_LENGTH) {
            throw new IllegalArgumentException(
                "Username must not exceed " + MAX_LENGTH + " characters"
            );
        }

        if (!USERNAME_PATTERN.matcher(trimmedValue).matches()) {
            throw new IllegalArgumentException(
                "Username can only contain letters, numbers, underscores and hyphens"
            );
        }

        this.value = trimmedValue;
    }

    public static Username of(String value) {
        return new Username(value);
    }

    @Override
    public String toString() {
        return value;
    }
}
