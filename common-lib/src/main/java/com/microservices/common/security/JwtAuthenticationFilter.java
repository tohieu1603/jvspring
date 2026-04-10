package com.microservices.common.security;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.web.filter.OncePerRequestFilter;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/**
 * Base JWT Authentication Filter.
 * Extend this class in services to customize behavior.
 *
 * Roles come from JWT claims (always available).
 * Permissions are resolved via {@link RolePermissionCacheService} (Redis+Caffeine).
 * If cache is unavailable, only role-based authorization works (degraded mode).
 */
public abstract class JwtAuthenticationFilter extends OncePerRequestFilter {

    private static final Logger log = LoggerFactory.getLogger(JwtAuthenticationFilter.class);

    protected abstract JwtTokenValidator getJwtValidator();

    /**
     * Hook for services to provide a permission cache service.
     * Default returns null (no permission resolution, roles-only mode).
     * Override to return an injected RolePermissionCacheService bean.
     */
    protected RolePermissionCacheService getPermissionCacheService() {
        return null;
    }

    /**
     * Hook for downstream services to add an optional token revocation check.
     * Default: no revocation check at service level (gateway handles it).
     */
    protected boolean isTokenRevoked(String tokenId) {
        return false;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
            FilterChain filterChain) throws ServletException, IOException {

        String authHeader = request.getHeader("Authorization");

        if (authHeader == null || !authHeader.startsWith("Bearer ")) {
            filterChain.doFilter(request, response);
            return;
        }

        String token = authHeader.substring(7);
        JwtTokenValidator validator = getJwtValidator();

        if (validator.validateToken(token) && !validator.isTokenExpired(token)) {
            // Extract jti for optional service-level revocation check
            String tokenId = null;
            try {
                tokenId = validator.extractTokenId(token);
            } catch (Exception ignored) {
                // Token without jti claim — skip revocation check
            }

            if (isTokenRevoked(tokenId)) {
                response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
                return;
            }

            String username = validator.getUsername(token);
            Long userId = validator.getUserId(token);
            List<String> roles = validator.getRoles(token);

            // Resolve permissions from cache (Redis+Caffeine)
            List<String> permissions = resolvePermissions(roles);

            // Build authorities: ROLE_xxx for roles + raw permission names
            List<SimpleGrantedAuthority> authorities = new ArrayList<>();
            for (String role : roles) {
                authorities.add(new SimpleGrantedAuthority(
                    role.startsWith("ROLE_") ? role : "ROLE_" + role));
            }
            for (String perm : permissions) {
                authorities.add(new SimpleGrantedAuthority(perm));
            }

            AuthenticatedUser principal = new AuthenticatedUser(userId, username, roles, permissions);

            UsernamePasswordAuthenticationToken authentication =
                new UsernamePasswordAuthenticationToken(principal, null, authorities);
            authentication.setDetails(new WebAuthenticationDetailsSource().buildDetails(request));

            SecurityContextHolder.getContext().setAuthentication(authentication);
        }

        filterChain.doFilter(request, response);
    }

    /**
     * Resolve permissions for given roles via cache service.
     * Returns empty list if cache service is not configured or fails.
     */
    private List<String> resolvePermissions(List<String> roles) {
        RolePermissionCacheService cacheService = getPermissionCacheService();
        if (cacheService == null) {
            return List.of();
        }
        try {
            return cacheService.getPermissionsForRoles(roles);
        } catch (Exception e) {
            log.warn("Failed to resolve permissions from cache, degraded to roles-only: {}",
                e.getMessage());
            return List.of();
        }
    }
}
