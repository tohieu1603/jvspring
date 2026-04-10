package com.example.auth_service.domain.model.token.valueobject;

import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.ToString;

import java.util.UUID;

/**
 * Value Object: family ID shared by all tokens from the same login session.
 * <p>
 * When token reuse is detected every token in the family is revoked,
 * forcing the user to re-authenticate (Rotation + Family Revocation pattern).
 * <p>
 * The constructor validates UUID format so corrupted strings from the
 * persistence layer cannot masquerade as valid families.
 */
@Getter
@ToString
@EqualsAndHashCode
public final class TokenFamily {

    private final String value;

    private TokenFamily(String value) {
        if (value == null || value.trim().isEmpty()) {
            throw new IllegalArgumentException("TokenFamily value cannot be null or empty");
        }
        UUID.fromString(value.trim()); // enforces UUID format
        this.value = value.trim();
    }

    /** Reconstitute from persistence. */
    public static TokenFamily of(String value) {
        return new TokenFamily(value);
    }

    /** Create a brand-new family (first token of a login session). */
    public static TokenFamily generate() {
        return new TokenFamily(UUID.randomUUID().toString());
    }

    public boolean isSameFamily(TokenFamily other) {
        return other != null && this.value.equals(other.value);
    }
}
