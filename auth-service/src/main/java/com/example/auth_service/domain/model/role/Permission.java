package com.example.auth_service.domain.model.role;

import com.example.auth_service.domain.model.role.valueobject.PermissionId;
import com.example.auth_service.domain.model.role.valueobject.PermissionName;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.ToString;

import java.time.Instant;

/**
 * Permission Entity (part of Role Aggregate)
 * Represents a specific permission that can be granted to roles
 */
@Getter
@EqualsAndHashCode(onlyExplicitlyIncluded = true)
@ToString(of = {"id", "name", "description"})
public class Permission {

    @EqualsAndHashCode.Include
    private PermissionId id;
    private PermissionName name;
    private String resource;  // USER, PRODUCT, ORDER
    private String action;    // READ, WRITE, DELETE
    private String description;
    private Instant createdAt;
    private Instant updatedAt;

    // Private constructor
    private Permission() {
    }

    /**
     * Factory method: Create new permission
     */
    public static Permission create(
        String resource,
        String action,
        String description
    ) {
        Permission permission = new Permission();
        permission.resource = resource.toUpperCase();
        permission.action = action.toUpperCase();
        permission.name = PermissionName.of(resource, action);
        permission.description = description;
        permission.createdAt = Instant.now();
        permission.updatedAt = Instant.now();
        return permission;
    }

    /**
     * Factory method: Reconstitute from persistence
     */
    public static Permission reconstitute(
        PermissionId id,
        String resource,
        String action,
        String description,
        Instant createdAt,
        Instant updatedAt
    ) {
        Permission permission = new Permission();
        permission.id = id;
        permission.resource = resource;
        permission.action = action;
        permission.name = PermissionName.of(resource, action);
        permission.description = description;
        permission.createdAt = createdAt;
        permission.updatedAt = updatedAt;
        return permission;
    }

    /**
     * Business Logic: Update description
     */
    public void updateDescription(String newDescription) {
        this.description = newDescription;
        this.updatedAt = Instant.now();
    }

    /**
     * Check if this permission grants access to a specific resource and action
     */
    public boolean grants(String resource, String action) {
        return name.isForResource(resource) && name.allowsAction(action);
    }

    // Package-private setter for ID
    void setId(PermissionId id) {
        if (this.id != null) {
            throw new IllegalStateException("Permission ID is already set");
        }
        this.id = id;
    }
}
