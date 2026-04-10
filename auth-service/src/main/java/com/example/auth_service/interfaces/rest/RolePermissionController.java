package com.example.auth_service.interfaces.rest;

import com.example.auth_service.infrastructure.persistence.jpa.entity.PermissionJpaEntity;
import com.example.auth_service.infrastructure.persistence.jpa.repository.RoleJpaRepository;
import com.example.auth_service.infrastructure.security.RolePermissionCacheWarmup;
import com.example.auth_service.interfaces.rest.dto.ApiResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * REST endpoint for role→permissions lookup.
 * Protected — requires ADMIN role (JWT via gateway).
 * Primarily for admin/debugging; services resolve permissions via Redis cache directly.
 */
@RestController
@RequestMapping("/api/auth/roles")
@Tag(name = "Role Permissions", description = "Role-permission management")
@RequiredArgsConstructor
public class RolePermissionController {

    private final RolePermissionCacheWarmup cacheWarmup;
    private final RoleJpaRepository roleJpaRepository;

    /**
     * Get permissions for a role name.
     * First tries Redis cache, falls back to DB if not cached.
     */
    @GetMapping("/{roleName}/permissions")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Get permissions for a role (admin only)")
    public ResponseEntity<ApiResponse<List<String>>> getPermissionsForRole(
        @PathVariable String roleName
    ) {
        // Try cache first
        List<String> cached = cacheWarmup.getCachedPermissions(roleName);
        if (cached != null) {
            return ResponseEntity.ok(ApiResponse.success("From cache", cached));
        }

        // Cache miss — load from DB and refresh cache
        List<String> permissions = roleJpaRepository.findByNameWithPermissions(roleName)
            .map(role -> role.getPermissions().stream()
                .map(PermissionJpaEntity::getName)
                .sorted()
                .toList())
            .orElse(List.of());

        // Warm cache for next request
        cacheWarmup.refreshRoleCache(roleName);

        return ResponseEntity.ok(ApiResponse.success("From DB", permissions));
    }
}
