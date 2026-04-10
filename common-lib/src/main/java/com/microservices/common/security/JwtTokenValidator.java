package com.microservices.common.security;

import java.util.List;

import javax.crypto.SecretKey;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;

/**
 * Shared JWT token validation utility.
 * Services can extend or use directly for token validation.
 * Token generation remains in auth-service (Single Responsibility).
 */
public class JwtTokenValidator {

    private final SecretKey secretKey;

    public JwtTokenValidator(String secret) {
        this.secretKey = Keys.hmacShaKeyFor(secret.getBytes());
    }

    public JwtTokenValidator(SecretKey secretKey) {
        this.secretKey = secretKey;
    }

    public boolean validateToken(String token) {
        try {
            Jwts.parser().verifyWith(secretKey).build().parseSignedClaims(token);
            return true;
        } catch (JwtException | IllegalArgumentException e) {
            return false;
        }
    }

    public Claims getClaims(String token) {
        return Jwts.parser()
            .verifyWith(secretKey)
            .build()
            .parseSignedClaims(token)
            .getPayload();
    }

    public String getSubject(String token) {
        return getClaims(token).getSubject();
    }

    public Long getUserId(String token) {
        return getClaims(token).get("userId", Long.class);
    }

    public String getUsername(String token) {
        return getSubject(token);
    }

    @SuppressWarnings("unchecked")
    public List<String> getRoles(String token) {
        List<String> roles = getClaims(token).get("roles", List.class);
        return roles != null ? roles : List.of();
    }

    @SuppressWarnings("unchecked")
    public List<String> getPermissions(String token) {
        List<String> permissions = getClaims(token).get("permissions", List.class);
        return permissions != null ? permissions : List.of();
    }

    public boolean isTokenExpired(String token) {
        try {
            return getClaims(token).getExpiration().before(new java.util.Date());
        } catch (JwtException e) {
            return true;
        }
    }

    /**
     * Extracts the JWT ID (jti) claim from the token.
     * Used for blacklist revocation checks against Redis key "blacklist:{jti}".
     *
     * @param token the JWT token string
     * @return the jti claim value, or null if the claim is absent (old tokens without jti)
     */
    public String extractTokenId(String token) {
        return getClaims(token).getId();
    }

    /**
     * Extracts the tokenVersion claim from the token.
     * Used to detect version mismatch after password changes or forced logouts.
     *
     * @param token the JWT token string
     * @return the tokenVersion claim value, or null if absent (old tokens)
     */
    public Integer extractTokenVersion(String token) {
        return getClaims(token).get("tokenVersion", Integer.class);
    }
}
