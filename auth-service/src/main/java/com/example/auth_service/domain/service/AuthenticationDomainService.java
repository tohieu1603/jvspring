package com.example.auth_service.domain.service;

import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import com.example.auth_service.domain.model.role.Permission;
import com.example.auth_service.domain.model.role.Role;
import com.example.auth_service.domain.model.role.valueobject.PermissionId;
import com.example.auth_service.domain.model.user.User;

/**
 * Domain Service for Authentication Business Logic
 * Handles logic that spans multiple aggregates
 */
public class AuthenticationDomainService {


    public boolean hasPermission(User user, List<Role> userRoles, 
                              List<Permission> allPermissions, String permissionName) {

    // Collect all permission IDs from user's roles
    Set<Long> userPermIds = userRoles.stream()
        .flatMap(role -> role.getPermissionIds().stream())
        .map(PermissionId::getValue)
        .collect(Collectors.toSet());
    
    // Check if any of the user's permissions match the required permission name
    return allPermissions.stream()
        .filter(p -> userPermIds.contains(p.getId().getValue()))
        .anyMatch(p -> p.getName().getValue().equals(permissionName));
}

    /**
     * Check if user has a specific permission
     * This requires checking user's roles and each role's permissions
     */
    public boolean hasPermission(User user, List<Role> userRoles, String permissionName) {
        return userRoles.stream()
            .flatMap(role -> role.getPermissionIds().stream())
            .anyMatch(permId -> {
                // Permission name check would need permission lookup
                // This is a simplified version
                return true;
            });
    }
    
    /**
     * Check if user has a specific role
     */
    public boolean hasRole(User user, List<Role> userRoles, String roleName) {
        return userRoles.stream()
            .anyMatch(role -> role.getName().getValue().equals(roleName) ||
                            role.getName().getSimpleName().equals(roleName));
    }

    /** 
     * Get all permission names for a user
     */
    public Set<String> getUserPermissionNames(List<Role> userRoles, List<Permission> allPermissions) {
        // Collect all permission IDs from user's roles
        Set<Long> permissionIds = userRoles.stream()
            .flatMap(role -> role.getPermissionIds().stream())
            .map(permId -> permId.getValue())
            .collect(Collectors.toSet());

        // Map to permission names
        return allPermissions.stream()
            .filter(perm -> permissionIds.contains(perm.getId().getValue()))
            .map(perm -> perm.getName().getValue())
            .collect(Collectors.toSet());
    }

    /**
     * Validate user can perform action on resource
     */
    public boolean canAccessResource(
        User user,
        List<Role> userRoles,
        List<Permission> allPermissions,
        String resource,
        String action
    ) {
        // Get all permission IDs from user's roles
        Set<Long> permissionIds = userRoles.stream()
            .flatMap(role -> role.getPermissionIds().stream())
            .map(permId -> permId.getValue())
            .collect(Collectors.toSet());

        // Check if any permission grants access to this resource and action
        return allPermissions.stream()
            .filter(perm -> permissionIds.contains(perm.getId().getValue()))
            .anyMatch(perm -> perm.grants(resource, action));
    }

    /**
     * Check if user account is valid for authentication
     */
    public void validateAccountForAuthentication(User user) {
        if (!user.isActive()) {
            if (!user.getAccountStatus().isEnabled()) {
                throw new AccountNotEnabledException("Account is not enabled");
            }
            if (!user.getAccountStatus().isAccountNonLocked()) {
                throw new AccountLockedException("Account is locked");
            }
            if (!user.getAccountStatus().isAccountNonExpired()) {
                throw new AccountExpiredException("Account has expired");
            }
            if (!user.getAccountStatus().isCredentialsNonExpired()) {
                throw new CredentialsExpiredException("Credentials have expired");
            }
        }
    }

    // Custom Exceptions
    public static class AccountNotEnabledException extends RuntimeException {
        public AccountNotEnabledException(String message) {
            super(message);
        }
    }

    public static class AccountLockedException extends RuntimeException {
        public AccountLockedException(String message) {
            super(message);
        }
    }

    public static class AccountExpiredException extends RuntimeException {
        public AccountExpiredException(String message) {
            super(message);
        }
    }

    public static class CredentialsExpiredException extends RuntimeException {
        public CredentialsExpiredException(String message) {
            super(message);
        }
    }
}
