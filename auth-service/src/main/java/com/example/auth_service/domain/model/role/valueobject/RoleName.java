package com.example.auth_service.domain.model.role.valueobject;

import lombok.Value;

/**
 * Value Object representing Role Name
 * Ensures role name follows naming conventions (e.g., ROLE_ADMIN, ROLE_USER)
 */
@Value
public class RoleName {

    private static final String ROLE_PREFIX = "ROLE_";

    String value;

    private RoleName(String value) {
        if (value == null || value.trim().isEmpty()) {
            throw new IllegalArgumentException("Role name cannot be null or empty");
        }

        String trimmedValue = value.trim().toUpperCase();

        if (!trimmedValue.startsWith(ROLE_PREFIX)) {
            trimmedValue = ROLE_PREFIX + trimmedValue;
        }

        this.value = trimmedValue;
    }

    public static RoleName of(String value) {
        return new RoleName(value);
    }

    /**
     * Common role names
     */
    public static RoleName admin() {
        return new RoleName("ROLE_ADMIN");
    }

    public static RoleName user() {
        return new RoleName("ROLE_USER");
    }

    public static RoleName manager() {
        return new RoleName("ROLE_MANAGER");
    }

    /**
     * Get role name without ROLE_ prefix
     */
    public String getSimpleName() {
        return value.substring(ROLE_PREFIX.length());
    }

    @Override
    public String toString() {
        return value;
    }
}
