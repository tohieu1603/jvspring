package com.example.auth_service.infrastructure.security;

import com.example.auth_service.domain.model.role.Role;
import com.example.auth_service.domain.model.role.valueobject.RoleId;
import com.example.auth_service.domain.model.role.valueobject.RoleName;
import com.example.auth_service.domain.model.role.valueobject.PermissionId;
import com.example.auth_service.domain.model.user.User;
import com.example.auth_service.domain.model.user.valueobject.*;
import com.example.auth_service.domain.repository.RoleRepository;
import io.jsonwebtoken.Claims;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

/**
 * Verifies that JwtTokenProvider generates JWT with roles but WITHOUT permissions.
 * This is the core assertion of the refactor.
 */
@ExtendWith(MockitoExtension.class)
class JwtTokenProviderTest {

    private static final String SECRET = "mySecretKeyForJWTTokenGenerationThatIsAtLeast256BitsLongForHS256Algorithm";
    private static final long EXPIRATION_MS = 900_000; // 15 min

    @Mock
    private RoleRepository roleRepository;

    private JwtTokenProvider tokenProvider;

    @BeforeEach
    void setUp() {
        tokenProvider = new JwtTokenProvider(SECRET, EXPIRATION_MS, roleRepository);
    }

    @Test
    void generatedTokenContainsRolesButNotPermissions() {
        // Arrange: user with ADMIN role
        User user = User.reconstitute(
            UserId.of(1L),
            Username.of("testuser"),
            Email.of("test@example.com"),
            Password.createEncoded("$2a$10$hashedpassword"),
            PersonName.of("Test", "User"),
            AccountStatus.createActive(),
            Set.of(RoleId.of(1L)),
            0, // tokenVersion
            Instant.now(),
            Instant.now()
        );

        Role adminRole = Role.reconstitute(
            RoleId.of(1L),
            RoleName.of("ROLE_ADMIN"),
            "Administrator",
            Set.of(PermissionId.of(10L), PermissionId.of(20L)),
            Instant.now(),
            Instant.now()
        );

        when(roleRepository.findByIdIn(any())).thenReturn(List.of(adminRole));

        // Act
        String token = tokenProvider.generateToken(user);

        // Assert: parse claims and verify structure
        Claims claims = tokenProvider.getAllClaims(token);

        assertThat(claims.getSubject()).isEqualTo("testuser");
        assertThat(claims.get("userId", Long.class)).isEqualTo(1L);
        assertThat(claims.get("email", String.class)).isEqualTo("test@example.com");
        assertThat(claims.get("jti", String.class)).isNotBlank();
        assertThat(claims.get("tokenVersion", Integer.class)).isEqualTo(0);

        // Roles MUST be present
        @SuppressWarnings("unchecked")
        List<String> roles = claims.get("roles", List.class);
        assertThat(roles).containsExactly("ROLE_ADMIN");

        // Permissions MUST NOT be present (removed in refactor)
        assertThat(claims.get("permissions")).isNull();
    }

    @Test
    void generatedTokenIsValid() {
        User user = User.reconstitute(
            UserId.of(2L),
            Username.of("bob"),
            Email.of("bob@example.com"),
            Password.createEncoded("$2a$10$hashedpassword"),
            PersonName.of("Bob", "Smith"),
            AccountStatus.createActive(),
            Set.of(),
            0,
            Instant.now(),
            Instant.now()
        );

        when(roleRepository.findByIdIn(any())).thenReturn(List.of());

        String token = tokenProvider.generateToken(user);

        assertThat(tokenProvider.validateToken(token)).isTrue();
        assertThat(tokenProvider.getUsernameFromToken(token)).isEqualTo("bob");
    }
}
