package com.microservices.common.security;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Unit tests for AuthenticatedUser — verifies roles and permissions fields,
 * including backward-compatible 3-arg constructor (no permissions).
 */
class AuthenticatedUserTest {

    @Test
    void fullConstructorSetsAllFields() {
        List<String> roles = List.of("ADMIN", "MANAGER");
        List<String> perms = List.of("ORDER_CREATE", "USER_DELETE");

        AuthenticatedUser user = new AuthenticatedUser(1L, "alice", roles, perms);

        assertThat(user.getUserId()).isEqualTo(1L);
        assertThat(user.getUsername()).isEqualTo("alice");
        assertThat(user.getRoles()).containsExactly("ADMIN", "MANAGER");
        assertThat(user.getPermissions()).containsExactly("ORDER_CREATE", "USER_DELETE");
    }

    @Test
    void backwardCompatibleConstructorSetsEmptyPermissions() {
        AuthenticatedUser user = new AuthenticatedUser(2L, "bob", List.of("USER"));

        assertThat(user.getPermissions()).isEmpty();
        assertThat(user.getRoles()).containsExactly("USER");
    }

    @Test
    void nullPermissionsDefaultsToEmptyList() {
        AuthenticatedUser user = new AuthenticatedUser(3L, "carol", List.of("USER"), null);

        assertThat(user.getPermissions()).isEmpty();
    }

    @Test
    void hasRole() {
        AuthenticatedUser user = new AuthenticatedUser(1L, "alice", List.of("ADMIN", "USER"));

        assertThat(user.hasRole("ADMIN")).isTrue();
        assertThat(user.hasRole("MANAGER")).isFalse();
    }

    @Test
    void hasAnyRole() {
        AuthenticatedUser user = new AuthenticatedUser(1L, "alice", List.of("ADMIN"));

        assertThat(user.hasAnyRole("MANAGER", "ADMIN")).isTrue();
        assertThat(user.hasAnyRole("MANAGER", "USER")).isFalse();
    }

    @Test
    void hasPermission() {
        AuthenticatedUser user = new AuthenticatedUser(
            1L, "alice", List.of("ADMIN"), List.of("ORDER_CREATE", "USER_DELETE"));

        assertThat(user.hasPermission("ORDER_CREATE")).isTrue();
        assertThat(user.hasPermission("PRODUCT_EDIT")).isFalse();
    }

    @Test
    void hasAnyPermission() {
        AuthenticatedUser user = new AuthenticatedUser(
            1L, "alice", List.of("ADMIN"), List.of("ORDER_CREATE"));

        assertThat(user.hasAnyPermission("PRODUCT_EDIT", "ORDER_CREATE")).isTrue();
        assertThat(user.hasAnyPermission("PRODUCT_EDIT", "USER_DELETE")).isFalse();
    }

    @Test
    void hasPermissionReturnsFalseWhenNoPermissions() {
        AuthenticatedUser user = new AuthenticatedUser(1L, "alice", List.of("ADMIN"));

        assertThat(user.hasPermission("ORDER_CREATE")).isFalse();
        assertThat(user.hasAnyPermission("ORDER_CREATE")).isFalse();
    }
}
