package com.example.auth_service.infrastructure.security;

import com.example.auth_service.infrastructure.persistence.jpa.entity.PermissionJpaEntity;
import com.example.auth_service.infrastructure.persistence.jpa.entity.RoleJpaEntity;
import com.example.auth_service.infrastructure.persistence.jpa.repository.RoleJpaRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.redis.core.SetOperations;
import org.springframework.data.redis.core.StringRedisTemplate;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

/**
 * Unit tests for RolePermissionCacheWarmup — verifies Redis Sets are written
 * correctly on startup and refresh/invalidate operations work.
 */
@ExtendWith(MockitoExtension.class)
class RolePermissionCacheWarmupTest {

    @Mock
    private RoleJpaRepository roleJpaRepository;

    @Mock
    private StringRedisTemplate redisTemplate;

    @Mock
    private SetOperations<String, String> setOperations;

    private RolePermissionCacheWarmup warmup;

    @BeforeEach
    void setUp() {
        warmup = new RolePermissionCacheWarmup(roleJpaRepository, redisTemplate);
    }

    @Test
    void warmUpCacheWritesAllRolesToRedis() {
        // Arrange
        RoleJpaEntity adminRole = buildRole("ADMIN", "USER_CREATE", "USER_DELETE");
        RoleJpaEntity userRole = buildRole("USER", "PROFILE_VIEW");
        when(roleJpaRepository.findAllWithPermissions()).thenReturn(List.of(adminRole, userRole));
        when(redisTemplate.delete(anyString())).thenReturn(true);
        when(redisTemplate.opsForSet()).thenReturn(setOperations);
        when(redisTemplate.expire(anyString(), any(Duration.class))).thenReturn(true);

        // Act
        warmup.warmUpCache();

        // Assert: 2 roles written to Redis
        verify(redisTemplate, times(2)).delete(anyString());
        verify(setOperations).add(eq("role_permissions:ADMIN"), any(String[].class));
        verify(setOperations).add(eq("role_permissions:USER"), any(String[].class));
        verify(redisTemplate).expire(eq("role_permissions:ADMIN"), eq(Duration.ofMinutes(5)));
        verify(redisTemplate).expire(eq("role_permissions:USER"), eq(Duration.ofMinutes(5)));
    }

    @Test
    void warmUpCacheWritesCorrectPermissionNames() {
        RoleJpaEntity adminRole = buildRole("ADMIN", "ORDER_CREATE", "USER_DELETE");
        when(roleJpaRepository.findAllWithPermissions()).thenReturn(List.of(adminRole));
        when(redisTemplate.delete(anyString())).thenReturn(true);
        when(redisTemplate.opsForSet()).thenReturn(setOperations);
        when(redisTemplate.expire(anyString(), any(Duration.class))).thenReturn(true);

        warmup.warmUpCache();

        // Capture the actual permission names written to Redis
        ArgumentCaptor<String[]> captor = ArgumentCaptor.forClass(String[].class);
        verify(setOperations).add(eq("role_permissions:ADMIN"), captor.capture());
        String[] writtenPerms = captor.getValue();
        assertThat(writtenPerms).containsExactlyInAnyOrder("ORDER_CREATE", "USER_DELETE");
    }

    @Test
    void warmUpCacheHandlesRedisFailureGracefully() {
        when(roleJpaRepository.findAllWithPermissions())
            .thenThrow(new RuntimeException("DB connection failed"));

        // Should not throw — non-fatal
        warmup.warmUpCache();
    }

    @Test
    void invalidateRoleCacheDeletesKey() {
        when(redisTemplate.delete("role_permissions:ADMIN")).thenReturn(true);

        warmup.invalidateRoleCache("ADMIN");

        verify(redisTemplate).delete("role_permissions:ADMIN");
    }

    @Test
    void getCachedPermissionsReturnsFromRedisSet() {
        when(redisTemplate.opsForSet()).thenReturn(setOperations);
        when(setOperations.members("role_permissions:ADMIN"))
            .thenReturn(Set.of("USER_CREATE", "ORDER_VIEW"));

        List<String> perms = warmup.getCachedPermissions("ADMIN");

        assertThat(perms).containsExactlyInAnyOrder("USER_CREATE", "ORDER_VIEW");
    }

    @Test
    void getCachedPermissionsReturnsNullWhenNotCached() {
        when(redisTemplate.opsForSet()).thenReturn(setOperations);
        when(setOperations.members("role_permissions:UNKNOWN")).thenReturn(Set.of());

        List<String> perms = warmup.getCachedPermissions("UNKNOWN");

        assertThat(perms).isNull();
    }

    @Test
    void emptyRoleDeletesKeyInsteadOfWritingEmptySet() {
        RoleJpaEntity emptyRole = buildRole("EMPTY");
        when(roleJpaRepository.findAllWithPermissions()).thenReturn(List.of(emptyRole));
        when(redisTemplate.delete(anyString())).thenReturn(true);

        warmup.warmUpCache();

        verify(redisTemplate).delete("role_permissions:EMPTY");
        // SADD should NOT be called for empty permissions
        verify(redisTemplate, never()).opsForSet();
    }

    // --- helpers ---

    private RoleJpaEntity buildRole(String name, String... permissionNames) {
        Set<PermissionJpaEntity> perms = new java.util.HashSet<>();
        long id = 1;
        for (String pn : permissionNames) {
            PermissionJpaEntity p = PermissionJpaEntity.builder()
                .id(id++)
                .name(pn)
                .resource(pn.split("_")[0])
                .action(pn.split("_").length > 1 ? pn.split("_")[1] : "")
                .description(pn + " permission")
                .createdAt(Instant.now())
                .updatedAt(Instant.now())
                .build();
            perms.add(p);
        }

        return RoleJpaEntity.builder()
            .id((long) name.hashCode())
            .name(name)
            .description(name + " role")
            .permissions(perms)
            .createdAt(Instant.now())
            .updatedAt(Instant.now())
            .build();
    }
}
