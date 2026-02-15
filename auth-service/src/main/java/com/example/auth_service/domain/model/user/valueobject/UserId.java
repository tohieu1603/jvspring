package com.example.auth_service.domain.model.user.valueobject;

import lombok.Value;

/**
 * Value Object representing User Identity
 * Immutable and encapsulates validation logic
 */
@Value
public class UserId {

    Long value;

    private UserId(Long value) {
        if (value == null) {
            throw new IllegalArgumentException("UserId cannot be null");
        }
        if (value <= 0) {
            throw new IllegalArgumentException("UserId must be positive");
        }
        this.value = value;
    }

    public static UserId of(Long value) {
        return new UserId(value);
    }

    public static UserId generate() {
        // Sẽ được generate bởi database hoặc ID generator
        return null;
    }
}
