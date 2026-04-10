package com.example.auth_service.infrastructure.security;

import com.example.auth_service.domain.model.user.User;
import com.example.auth_service.domain.model.role.Role;
import com.example.auth_service.domain.repository.RoleRepository;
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
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Infrastructure implementation of JWT token generation and validation
 */
@Component
public class JwtTokenProvider {

    private final SecretKey secretKey;
    private final long jwtExpiration;
    private final RoleRepository roleRepository;

    public JwtTokenProvider(
        @Value("${jwt.secret}") String secret,
        @Value("${jwt.expiration}") long jwtExpiration,
        RoleRepository roleRepository
    ) {
        this.secretKey = Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
        this.jwtExpiration = jwtExpiration;
        this.roleRepository = roleRepository;
    }

    /**
     * Generate JWT token from User domain model
     */
    public String generateToken(User user) {
        // Load roles only — permissions are resolved via Redis cache at service level
        List<Role> roles = roleRepository.findByIdIn(user.getRoleIds());

        Map<String, Object> claims = new HashMap<>();
        claims.put("jti", UUID.randomUUID().toString());
        claims.put("userId", user.getId().getValue());
        claims.put("email", user.getEmail().getValue());
        claims.put("roles", roles.stream()
            .map(role -> role.getName().getValue())
            .collect(Collectors.toList()));
        claims.put("tokenVersion", user.getTokenVersion());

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

    /**
     * Extract the JWT ID (jti claim) from a token.
     * Returns null when the claim is absent (legacy tokens issued before this feature).
     */
    public String extractTokenId(String token) {
        Claims claims = getAllClaims(token);
        return claims.get("jti", String.class);
    }

    /**
     * Extract the expiration instant from a token.
     */
    public Instant extractExpiration(String token) {
        Claims claims = getAllClaims(token);
        return claims.getExpiration().toInstant();
    }

    /**
     * Extract the tokenVersion claim from a token.
     * Returns 0 when the claim is absent (legacy tokens without version).
     */
    public int extractTokenVersion(String token) {
        Claims claims = getAllClaims(token);
        Integer version = claims.get("tokenVersion", Integer.class);
        return version != null ? version : 0;
    }

    /**
     * Extract userId claim from a token.
     */
    public Long extractUserId(String token) {
        Claims claims = getAllClaims(token);
        return claims.get("userId", Long.class);
    }
}
