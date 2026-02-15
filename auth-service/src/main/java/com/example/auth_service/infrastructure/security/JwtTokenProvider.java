package com.example.auth_service.infrastructure.security;

import com.example.auth_service.domain.model.user.User;
import com.example.auth_service.domain.model.role.Role;
import com.example.auth_service.domain.model.role.Permission;
import com.example.auth_service.domain.repository.RoleRepository;
import com.example.auth_service.domain.repository.PermissionRepository;
import io.jsonwebtoken.*;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import java.util.Set;

/**
 * Infrastructure implementation of JWT token generation and validation
 */
@Component
public class JwtTokenProvider {

    private final SecretKey secretKey;
    private final long jwtExpiration;
    private final RoleRepository roleRepository;
    private final PermissionRepository permissionRepository;

    public JwtTokenProvider(
        @Value("${jwt.secret}") String secret,
        @Value("${jwt.expiration}") long jwtExpiration,
        RoleRepository roleRepository,
        PermissionRepository permissionRepository
    ) {
        this.secretKey = Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
        this.jwtExpiration = jwtExpiration;
        this.roleRepository = roleRepository;
        this.permissionRepository = permissionRepository;
    }

    /**
     * Generate JWT token from User domain model
     */
    public String generateToken(User user) {
        // Load roles and permissions
        List<Role> roles = roleRepository.findByIdIn(user.getRoleIds());

        Set<Long> permissionIds = roles.stream()
            .flatMap(role -> role.getPermissionIds().stream())
            .map(permId -> permId.getValue())
            .collect(Collectors.toSet());

        List<Permission> permissions = permissionRepository.findByIdIn(
            permissionIds.stream()
                .map(id -> com.example.auth_service.domain.model.role.valueobject.PermissionId.of(id))
                .collect(Collectors.toSet())
        );

        Map<String, Object> claims = new HashMap<>();
        claims.put("userId", user.getId().getValue());
        claims.put("email", user.getEmail().getValue());
        claims.put("roles", roles.stream()
            .map(role -> role.getName().getValue())
            .collect(Collectors.toList()));
        claims.put("permissions", permissions.stream()
            .map(perm -> perm.getName().getValue())
            .collect(Collectors.toList()));

        Instant now = Instant.now();
        Instant expiration = now.plusMillis(jwtExpiration);

        return Jwts.builder()
            .claims(claims)
            .subject(user.getUsername().getValue())
            .issuedAt(Date.from(now))
            .expiration(Date.from(expiration))
            .signWith(secretKey)
            .compact();
    }

    /**
     * Validate JWT token
     */
    public boolean validateToken(String token) {
        try {
            Jwts.parser()
                .verifyWith(secretKey)
                .build()
                .parseSignedClaims(token);
            return true;
        } catch (JwtException | IllegalArgumentException e) {
            return false;
        }
    }

    /**
     * Get username from token
     */
    public String getUsernameFromToken(String token) {
        Claims claims = Jwts.parser()
            .verifyWith(secretKey)
            .build()
            .parseSignedClaims(token)
            .getPayload();

        return claims.getSubject();
    }

    /**
     * Get all claims from token
     */
    public Claims getAllClaims(String token) {
        return Jwts.parser()
            .verifyWith(secretKey)
            .build()
            .parseSignedClaims(token)
            .getPayload();
    }

    /**
     * Get expiration time in seconds
     */
    public Long getExpirationTime() {
        return jwtExpiration / 1000; // Convert to seconds
    }
}
