package com.example.auth_service.domain.model.role.valueobject;

import lombok.Value;

/**
 * Value Object representing Permission Identity
 */
@Value
public class PermissionId {

    Long value;

    private PermissionId(Long value) {
        if (value == null) {
            throw new IllegalArgumentException("PermissionId cannot be null");
        }
        if (value <= 0) {
            throw new IllegalArgumentException("PermissionId must be positive");
        }
        this.value = value;
    }

    public static PermissionId of(Long value) {
        return new PermissionId(value);
    }
}
