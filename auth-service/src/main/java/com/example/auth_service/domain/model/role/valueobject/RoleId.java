package com.example.auth_service.domain.model.role.valueobject;

import lombok.Value;

/**
 * Value Object representing Role Identity
 */
@Value
public class RoleId {

    Long value;

    private RoleId(Long value) {
        if (value == null) {
            throw new IllegalArgumentException("RoleId cannot be null");
        }
        if (value <= 0) {
            throw new IllegalArgumentException("RoleId must be positive");
        }
        this.value = value;
    }

    public static RoleId of(Long value) {
        return new RoleId(value);
    }
}
