package com.microservices.common.security;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.data.redis.core.SetOperations;
import org.springframework.data.redis.core.StringRedisTemplate;

import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

/**
 * Unit tests for RedisRolePermissionCacheService.
 * Verifies the two-layer cache (Caffeine → Redis → empty fallback).
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class RedisRolePermissionCacheServiceTest {

    @Mock
    private StringRedisTemplate redisTemplate;

    @Mock
    private SetOperations<String, String> setOperations;

    private RedisRolePermissionCacheService cacheService;

    @BeforeEach
    void setUp() {
        when(redisTemplate.opsForSet()).thenReturn(setOperations);
        cacheService = new RedisRolePermissionCacheService(redisTemplate);
    }

    @Test
    void returnsPermissionsFromRedisSet() {
        when(setOperations.members("role_permissions:ADMIN"))
            .thenReturn(Set.of("ORDER_CREATE", "USER_DELETE", "PRODUCT_VIEW"));

        List<String> perms = cacheService.getPermissionsForRoles(List.of("ADMIN"));

        assertThat(perms).containsExactlyInAnyOrder("ORDER_CREATE", "USER_DELETE", "PRODUCT_VIEW");
    }

    @Test
    void mergesPermissionsFromMultipleRoles() {
        when(setOperations.members("role_permissions:ADMIN"))
            .thenReturn(Set.of("ORDER_CREATE", "USER_DELETE"));
        when(setOperations.members("role_permissions:MANAGER"))
            .thenReturn(Set.of("ORDER_CREATE", "ORDER_VIEW"));

        List<String> perms = cacheService.getPermissionsForRoles(List.of("ADMIN", "MANAGER"));

        // Deduplicated: ORDER_CREATE appears in both roles
        assertThat(perms).containsExactlyInAnyOrder("ORDER_CREATE", "USER_DELETE", "ORDER_VIEW");
    }

    @Test
    void returnsEmptyListForUnknownRole() {
        when(setOperations.members("role_permissions:UNKNOWN")).thenReturn(Set.of());

        List<String> perms = cacheService.getPermissionsForRoles(List.of("UNKNOWN"));

        assertThat(perms).isEmpty();
    }

    @Test
    void returnsEmptyListForNullInput() {
        assertThat(cacheService.getPermissionsForRoles(null)).isEmpty();
        assertThat(cacheService.getPermissionsForRoles(List.of())).isEmpty();
    }

    @Test
    void fallsBackToEmptyWhenRedisThrows() {
        when(setOperations.members("role_permissions:ADMIN"))
            .thenThrow(new RuntimeException("Redis connection refused"));

        List<String> perms = cacheService.getPermissionsForRoles(List.of("ADMIN"));

        assertThat(perms).isEmpty();
    }

    @Test
    void caffeineServesFromLocalCacheOnSecondCall() {
        when(setOperations.members("role_permissions:ADMIN"))
            .thenReturn(Set.of("ORDER_CREATE"));

        // First call: Redis hit, cached in Caffeine
        List<String> first = cacheService.getPermissionsForRoles(List.of("ADMIN"));
        assertThat(first).containsExactly("ORDER_CREATE");

        // Simulate Redis going down
        when(setOperations.members("role_permissions:ADMIN"))
            .thenThrow(new RuntimeException("Redis down"));

        // Second call: served from Caffeine local cache
        List<String> second = cacheService.getPermissionsForRoles(List.of("ADMIN"));
        assertThat(second).containsExactly("ORDER_CREATE");
    }

    @Test
    void returnsEmptyWhenRedisMembersReturnsNull() {
        when(setOperations.members("role_permissions:ADMIN")).thenReturn(null);

        List<String> perms = cacheService.getPermissionsForRoles(List.of("ADMIN"));

        assertThat(perms).isEmpty();
    }
}
