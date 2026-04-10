package com.example.auth_service.infrastructure.security;

import com.example.auth_service.infrastructure.persistence.jpa.entity.PermissionJpaEntity;
import com.example.auth_service.infrastructure.persistence.jpa.entity.RoleJpaEntity;
import com.example.auth_service.infrastructure.persistence.jpa.repository.RoleJpaRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Warms up Redis with role→permissions mappings on startup and provides
 * cache refresh/invalidation methods for when permissions change.
 *
 * Redis storage: SET at key "role_permissions:{roleName}" containing permission names.
 * Uses SADD/SMEMBERS — no separator collision risk.
 * TTL: 5 minutes (self-healing if entries expire before refresh).
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class RolePermissionCacheWarmup {

    /** Must match RedisRolePermissionCacheService.REDIS_KEY_PREFIX in common-lib. */
    private static final String REDIS_KEY_PREFIX = "role_permissions:";
    private static final Duration CACHE_TTL = Duration.ofMinutes(5);

    private final RoleJpaRepository roleJpaRepository;
    private final StringRedisTemplate redisTemplate;

    /**
     * On startup, load all roles with their permissions from DB and write to Redis.
     */
    @EventListener(ApplicationReadyEvent.class)
    @Transactional(readOnly = true)
    public void warmUpCache() {
        try {
            List<RoleJpaEntity> roles = roleJpaRepository.findAllWithPermissions();
            int count = 0;

            for (RoleJpaEntity role : roles) {
                cacheRolePermissions(role);
                count++;
            }

            log.info("Warmed up Redis role-permission cache: {} roles cached", count);
        } catch (Exception e) {
            // Non-fatal: services fall back to roles-only auth
            log.warn("Could not warm up role-permission cache on startup: {}", e.getMessage());
        }
    }

    /**
     * Refresh cache for a specific role (call after permission grant/revoke).
     */
    @Transactional(readOnly = true)
    public void refreshRoleCache(String roleName) {
        try {
            roleJpaRepository.findByNameWithPermissions(roleName)
                .ifPresent(this::cacheRolePermissions);
            log.debug("Refreshed permission cache for role: {}", roleName);
        } catch (Exception e) {
            log.warn("Failed to refresh cache for role {}: {}", roleName, e.getMessage());
        }
    }

    /**
     * Invalidate cache for a specific role.
     */
    public void invalidateRoleCache(String roleName) {
        try {
            redisTemplate.delete(REDIS_KEY_PREFIX + roleName);
            log.debug("Invalidated permission cache for role: {}", roleName);
        } catch (Exception e) {
            log.warn("Failed to invalidate cache for role {}: {}", roleName, e.getMessage());
        }
    }

    /**
     * Get permissions for a role from Redis Set.
     * Returns null if not cached (signals cache miss to caller).
     */
    public List<String> getCachedPermissions(String roleName) {
        try {
            Set<String> members = redisTemplate.opsForSet().members(REDIS_KEY_PREFIX + roleName);
            if (members != null && !members.isEmpty()) {
                return new ArrayList<>(members);
            }
        } catch (Exception e) {
            log.warn("Redis unavailable for role permissions: {}", e.getMessage());
        }
        return null;
    }

    /**
     * Write role permissions to Redis as a Set with TTL.
     * Deletes old key first to ensure clean replacement.
     */
    private void cacheRolePermissions(RoleJpaEntity role) {
        String key = REDIS_KEY_PREFIX + role.getName();
        Set<String> permissionNames = role.getPermissions().stream()
            .map(PermissionJpaEntity::getName)
            .collect(Collectors.toSet());

        if (permissionNames.isEmpty()) {
            redisTemplate.delete(key);
            return;
        }

        // Atomic replace: delete old set, add new members, set TTL
        redisTemplate.delete(key);
        redisTemplate.opsForSet().add(key, permissionNames.toArray(String[]::new));
        redisTemplate.expire(key, CACHE_TTL);
    }
}
