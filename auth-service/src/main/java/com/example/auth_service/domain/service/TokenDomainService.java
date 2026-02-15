package com.example.auth_service.domain.service;

import com.example.auth_service.domain.model.token.RefreshToken;
import com.example.auth_service.domain.model.user.User;
import com.example.auth_service.domain.model.user.valueobject.UserId;

/**
 * Domain Service for Token Management Business Logic
 */
public class TokenDomainService {

    /**
     * Create a new refresh token for user
     */
    public RefreshToken createRefreshTokenForUser(User user, int expiryDays) {
        if (!user.isActive()) {
            throw new IllegalStateException("Cannot create token for inactive user");
        }

        return RefreshToken.create(user.getId(), expiryDays);
    }

    /**
     * Rotate refresh token (revoke old, create new)
     */
    public RefreshToken rotateRefreshToken(RefreshToken oldToken, int expiryDays) {
        // Verify old token is valid before rotation
        oldToken.verifyValidity();

        // Revoke old token
        oldToken.revoke();

        // Create new token for same user
        RefreshToken newToken = RefreshToken.create(oldToken.getUserId(), expiryDays);

        return newToken;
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
     * Check if token should be rotated (e.g., close to expiry)
     */
    public boolean shouldRotateToken(RefreshToken token, long rotationThresholdSeconds) {
        return token.isValid() && token.willExpireSoon(rotationThresholdSeconds);
    }

    // Custom Exception
    public static class TokenOwnershipException extends RuntimeException {
        public TokenOwnershipException(String message) {
            super(message);
        }
    }
}
