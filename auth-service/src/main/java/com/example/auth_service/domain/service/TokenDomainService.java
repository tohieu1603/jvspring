package com.example.auth_service.domain.service;

import com.example.auth_service.domain.model.token.RefreshToken;
import com.example.auth_service.domain.model.token.valueobject.RevokedReason;
import com.example.auth_service.domain.model.token.valueobject.TokenFamily;
import com.example.auth_service.domain.model.user.User;
import com.example.auth_service.domain.model.user.valueobject.UserId;
import com.example.auth_service.domain.repository.RefreshTokenRepository;

import java.util.List;

/**
 * Domain Service for Token Management Business Logic.
 * Handles cross-aggregate operations: rotation, reuse detection, family revocation.
 */
public class TokenDomainService {

    /**
     * Create a new refresh token for user (first token after login)
     */
    public RefreshToken createRefreshTokenForUser(User user, int expiryDays) {
        if (!user.isActive()) {
            throw new IllegalStateException("Cannot create token for inactive user");
        }
        return RefreshToken.create(user.getId(), expiryDays);
    }

    /**
     * Rotate refresh token — revoke old, create new in same family.
     * Detects token reuse attacks and revokes entire family if detected.
     *
     * @return new token if rotation succeeds
     * @throws TokenReuseDetectedException if the old token was already revoked (reuse attack)
     */
    public RefreshToken rotateRefreshToken(
        RefreshToken oldToken,
        int expiryDays,
        RefreshTokenRepository tokenRepository
    ) {
        // REUSE DETECTION: if token is already revoked, someone is replaying a stolen token
        if (oldToken.isReuseAttempt()) {
            // Revoke ALL tokens in this family — nuclear option
            revokeTokenFamily(oldToken.getFamily(), tokenRepository);

            throw new TokenReuseDetectedException(
                "Token reuse detected for family " + oldToken.getFamily().getValue()
                + " at generation " + oldToken.getGeneration().getValue()
                + ". All tokens in family revoked."
            );
        }

        // Normal flow: verify validity
        oldToken.verifyValidity();

        // Revoke old token with NORMAL reason
        oldToken.revoke(RevokedReason.NORMAL);

        // Create new token in same family, next generation
        return RefreshToken.rotate(oldToken, expiryDays);
    }

    /**
     * Revoke all tokens in a family — triggered by reuse detection
     */
    public void revokeTokenFamily(TokenFamily family, RefreshTokenRepository tokenRepository) {
        List<RefreshToken> familyTokens = tokenRepository.findByFamily(family);
        for (RefreshToken token : familyTokens) {
            if (!token.isRevoked()) {
                token.revoke(RevokedReason.FAMILY_REVOKED);
                tokenRepository.save(token);
            }
        }
    }

    /**
     * Validate token belongs to user
     */
    public void validateTokenOwnership(RefreshToken token, UserId userId) {
        if (!token.belongsTo(userId)) {
            throw new TokenOwnershipException(
                "Token does not belong to user: " + userId.getValue()
            );
        }
    }

    /**
     * Check if token should be rotated (close to expiry)
     */
    public boolean shouldRotateToken(RefreshToken token, long rotationThresholdSeconds) {
        return token.isValid() && token.willExpireSoon(rotationThresholdSeconds);
    }

    // Exceptions
    public static class TokenOwnershipException extends RuntimeException {
        public TokenOwnershipException(String message) {
            super(message);
        }
    }

    public static class TokenReuseDetectedException extends RuntimeException {
        public TokenReuseDetectedException(String message) {
            super(message);
        }
    }
}
