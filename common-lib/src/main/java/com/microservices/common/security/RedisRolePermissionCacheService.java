package com.microservices.common.security;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.TimeUnit;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.redis.core.StringRedisTemplate;

import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;

/**
 * Redis + Caffeine two-layer cache for role→permissions resolution.
 *
 * Lookup order:
 *  1. Caffeine local cache (TTL 2 min) — survives Redis downtime.
 *     Permission revocation propagation latency = Caffeine TTL (2 min max).
 *  2. Redis Sets (TTL 5 min) — shared across service instances.
 *     Uses SMEMBERS to read; auth-service writes via SADD.
 *  3. Fallback: empty list (only role-based auth works).
 *
 * Auth-service pre-warms Redis on startup; cache misses are tolerated
 * because the gateway + JWT roles still enforce access control.
 */
public class RedisRolePermissionCacheService implements RolePermissionCacheService {

    private static final Logger log = LoggerFactory.getLogger(RedisRolePermissionCacheService.class);

    /** Redis key prefix — must match auth-service's RolePermissionCacheWarmup. */
    public static final String REDIS_KEY_PREFIX = "role_permissions:";

    private final StringRedisTemplate redisTemplate;

    /** Local in-process cache: roleName → List<permissionName>. */
    private final Cache<String, List<String>> localCache;

    public RedisRolePermissionCacheService(StringRedisTemplate redisTemplate) {
        this.redisTemplate = redisTemplate;
        this.localCache = Caffeine.newBuilder()
            .maximumSize(200)
            .expireAfterWrite(2, TimeUnit.MINUTES)
            .build();
    }

    @Override
    public List<String> getPermissionsForRoles(List<String> roleNames) {
        if (roleNames == null || roleNames.isEmpty()) {
            return List.of();
        }

        Set<String> merged = new LinkedHashSet<>();
        for (String roleName : roleNames) {
            List<String> perms = getPermissionsForRole(roleName);
            merged.addAll(perms);
        }
        return new ArrayList<>(merged);
    }

    private List<String> getPermissionsForRole(String roleName) {
        // Layer 1: local cache
        List<String> cached = localCache.getIfPresent(roleName);
        if (cached != null) {
            return cached;
        }

        // Layer 2: Redis Set (SMEMBERS) — no separator collision risk
        try {
            Set<String> members = redisTemplate.opsForSet().members(REDIS_KEY_PREFIX + roleName);
            if (members != null && !members.isEmpty()) {
                List<String> permissions = new ArrayList<>(members);
                localCache.put(roleName, permissions);
                return permissions;
            }
        } catch (Exception e) {
            log.warn("Redis unavailable for role permissions lookup, role={}: {}",
                roleName, e.getMessage());
        }

        // Layer 3: no data available — return empty (degraded mode: roles-only auth)
        return List.of();
    }
}
