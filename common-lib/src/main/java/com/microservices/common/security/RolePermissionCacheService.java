package com.microservices.common.security;

import java.util.List;

/**
 * Resolves permissions for given role names.
 * Services provide their own implementation (Redis+Caffeine or direct DB).
 * Used by JwtAuthenticationFilter to enrich SecurityContext with permissions.
 */
public interface RolePermissionCacheService {

    /**
     * Get merged unique permissions for the given role names.
     *
     * @param roleNames role names extracted from JWT (e.g. ["ADMIN", "MANAGER"])
     * @return deduplicated list of permission names (e.g. ["USER_CREATE", "ORDER_VIEW"])
     */
    List<String> getPermissionsForRoles(List<String> roleNames);
}
