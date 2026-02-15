package com.example.auth_service.domain.model.role.valueobject;

import lombok.Value;

/**
 * Value Object representing Permission Name
 * Format: RESOURCE_ACTION (e.g., USER_READ, PRODUCT_WRITE)
 */
@Value
public class PermissionName {

    String resource;
    String action;
    String value;

    private PermissionName(String resource, String action) {
        if (resource == null || resource.trim().isEmpty()) {
            throw new IllegalArgumentException("Permission resource cannot be null or empty");
        }
        if (action == null || action.trim().isEmpty()) {
            throw new IllegalArgumentException("Permission action cannot be null or empty");
        }

        this.resource = resource.trim().toUpperCase();
        this.action = action.trim().toUpperCase();
        this.value = this.resource + "_" + this.action;
    }
    
    public static PermissionName of(String resource, String action) {
        return new PermissionName(resource, action);
    }

    /**
     * Create from formatted string (e.g., "USER_READ")
     */
    public static PermissionName fromString(String permission) {
        if (permission == null || permission.trim().isEmpty()) {
            throw new IllegalArgumentException("Permission string cannot be null or empty");
        }

        String[] parts = permission.trim().toUpperCase().split("_", 2);
        if (parts.length != 2) {
            throw new IllegalArgumentException(
                "Invalid permission format. Expected: RESOURCE_ACTION, got: " + permission
            );
        }

        return new PermissionName(parts[0], parts[1]);
    }

    /**
     * Check if this permission applies to a specific resource
     */
    public boolean isForResource(String resourceName) {
        return this.resource.equalsIgnoreCase(resourceName);
    }

    /**
     * Check if this permission allows a specific action
     */
    public boolean allowsAction(String actionName) {
        return this.action.equalsIgnoreCase(actionName);
    }

    @Override
    public String toString() {
        return value;
    }
}
