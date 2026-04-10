package com.microservices.common.security;

import java.util.List;

import lombok.Getter;

/**
 * Represents an authenticated user extracted from JWT token.
 * Roles come from JWT claims; permissions resolved via Redis cache.
 * Used across all services for consistent user context.
 */
@Getter
public class AuthenticatedUser {
    private final Long userId;
    private final String username;
    private final List<String> roles;
    private final List<String> permissions;

    /** Full constructor with permissions (resolved from cache). */
    public AuthenticatedUser(Long userId, String username, List<String> roles, List<String> permissions) {
        this.userId = userId;
        this.username = username;
        this.roles = roles;
        this.permissions = permissions != null ? permissions : List.of();
    }

    /** Backward-compatible constructor (no permissions, degraded mode). */
    public AuthenticatedUser(Long userId, String username, List<String> roles) {
        this(userId, username, roles, List.of());
    }

    public boolean hasRole(String role) {
        return roles != null && roles.contains(role);
    }

    public boolean hasAnyRole(String... checkRoles) {
        if (roles == null) return false;
        for (String role : checkRoles) {
            if (roles.contains(role)) return true;
        }
        return false;
    }

    public boolean hasPermission(String permission) {
        return permissions != null && permissions.contains(permission);
    }

    public boolean hasAnyPermission(String... checkPermissions) {
        if (permissions == null) return false;
        for (String perm : checkPermissions) {
            if (permissions.contains(perm)) return true;
        }
        return false;
    }
}
