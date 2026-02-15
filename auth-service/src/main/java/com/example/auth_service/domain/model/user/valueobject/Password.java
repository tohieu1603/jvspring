package com.example.auth_service.domain.model.user.valueobject;

import lombok.Value;

/**
 * Value Object representing User Password
 * Encapsulates password validation rules and encoding state
 */
@Value
public class Password {

    private static final int MIN_LENGTH = 8;
    private static final int MAX_LENGTH = 100;

    String value;
    boolean encoded;

    private Password(String value, boolean encoded) {
        if (value == null || value.isEmpty()) {
            throw new IllegalArgumentException("Password cannot be null or empty");
        }

        if (!encoded) {
            validateRawPassword(value);
        }

        this.value = value;
        this.encoded = encoded;
    }

    /**
     * Create password from raw (unencoded) string
     */
    public static Password createRaw(String rawPassword) {
        return new Password(rawPassword, false);
    }

    /**
     * Create password from encoded string (e.g., BCrypt hash)
     */
    public static Password createEncoded(String encodedPassword) {
        return new Password(encodedPassword, true);
    }

    private void validateRawPassword(String password) {
        if (password.length() < MIN_LENGTH) {
            throw new IllegalArgumentException(
                "Password must be at least " + MIN_LENGTH + " characters long"
            );
        }

        if (password.length() > MAX_LENGTH) {
            throw new IllegalArgumentException(
                "Password must not exceed " + MAX_LENGTH + " characters"
            );
        }

        // Có thể thêm các rule khác: uppercase, lowercase, digit, special char
        if (!containsDigit(password)) {
            throw new IllegalArgumentException("Password must contain at least one digit");
        }

        if (!containsLetter(password)) {
            throw new IllegalArgumentException("Password must contain at least one letter");
        }
    }

    private boolean containsDigit(String password) {
        return password.chars().anyMatch(Character::isDigit);
    }

    private boolean containsLetter(String password) {
        return password.chars().anyMatch(Character::isLetter);
    }

    /**
     * Check if this password needs encoding
     */
    public boolean needsEncoding() {
        return !encoded;
    }

    @Override
    public String toString() {
        return "Password{encoded=" + encoded + ", length=" + value.length() + "}";
    }
}
