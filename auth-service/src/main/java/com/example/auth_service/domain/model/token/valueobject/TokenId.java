package com.example.auth_service.domain.model.token.valueobject;

import lombok.Value;

/**
 * Value Object representing Token Identity
 */
@Value
public class TokenId {

    Long value;

    private TokenId(Long value) {
        if (value == null) {
            throw new IllegalArgumentException("TokenId cannot be null");
        }
        if (value <= 0) {
            throw new IllegalArgumentException("TokenId must be positive");
        }
        this.value = value;
    }

    public static TokenId of(Long value) {
        return new TokenId(value);
    }
}
