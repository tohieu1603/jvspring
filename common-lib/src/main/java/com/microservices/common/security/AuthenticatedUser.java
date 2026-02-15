package com.microservices.common.security;

import java.util.List;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * Represents an authenticated user extracted from JWT token.
 * Used across all services for consistent user context.
 */
@Getter
@AllArgsConstructor
public class AuthenticatedUser {
    private final Long userId;
    private final String username;
    private final List<String> roles;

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
}
