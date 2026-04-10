package com.example.catalog_service.infrastructure.security;

import org.springframework.stereotype.Component;

import com.microservices.common.security.JwtAuthenticationFilter;
import com.microservices.common.security.JwtTokenValidator;
import com.microservices.common.security.RolePermissionCacheService;

import lombok.RequiredArgsConstructor;

/**
 * Catalog service JWT filter with permission resolution via Redis+Caffeine cache.
 */
@Component
@RequiredArgsConstructor
public class CatalogJwtAuthenticationFilter extends JwtAuthenticationFilter {

    private final JwtTokenValidator jwtValidator;
    private final RolePermissionCacheService permissionCacheService;

    @Override
    protected JwtTokenValidator getJwtValidator() {
        return jwtValidator;
    }

    @Override
    protected RolePermissionCacheService getPermissionCacheService() {
        return permissionCacheService;
    }
}
