package com.example.auth_service.domain.model.token.valueobject;

import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.ToString;

/**
 * Value Object: monotonically increasing rotation depth within a token family.
 * <p>
 * Root token starts at 0. Each successful rotation increments by 1.
 * A gap or replay of an older generation signals a potential token-theft attack.
 */
@Getter
@ToString
@EqualsAndHashCode
public final class GenerationNumber {

    private final int value;

    private GenerationNumber(int value) {
        if (value < 0) {
            throw new IllegalArgumentException("GenerationNumber must be >= 0, got: " + value);
        }
        this.value = value;
    }

    public static GenerationNumber of(int value) {
        return new GenerationNumber(value);
    }

    /** Generation 0 — the first token issued for a new family (after login). */
    public static GenerationNumber root() {
        return new GenerationNumber(0);
    }

    public boolean isRoot() {
        return value == 0;
    }

    public GenerationNumber next() {
        if (value == Integer.MAX_VALUE) {
            throw new IllegalStateException("GenerationNumber overflow — rotate session instead");
        }
        return new GenerationNumber(value + 1);
    }

    // Comparison helpers (useful in reuse-detection policies)
    public boolean isAfter(GenerationNumber other) {
        return this.value > other.value;
    }

    public boolean isBefore(GenerationNumber other) {
        return this.value < other.value;
    }

    public boolean isSameAs(GenerationNumber other) {
        return this.value == other.value;
    }

    /** Signed distance: positive means this is further along the chain. */
    public int difference(GenerationNumber other) {
        return this.value - other.value;
    }
}
