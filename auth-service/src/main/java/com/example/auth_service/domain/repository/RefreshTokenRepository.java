package com.example.auth_service.domain.repository;

import com.example.auth_service.domain.model.token.RefreshToken;
import com.example.auth_service.domain.model.token.valueobject.TokenId;
import com.example.auth_service.domain.model.token.valueobject.TokenValue;
import com.example.auth_service.domain.model.user.valueobject.UserId;

import java.util.List;
import java.util.Optional;

/**
 * Domain Repository Interface for RefreshToken Aggregate
 */
public interface RefreshTokenRepository {

    /**
     * Save a refresh token (insert or update)
     */
    RefreshToken save(RefreshToken token);

    /**
     * Find token by ID
     */
    Optional<RefreshToken> findById(TokenId tokenId);

    /**
     * Find token by token value
     */
    Optional<RefreshToken> findByTokenValue(TokenValue tokenValue);

    /**
     * Find all tokens for a user
     */
    List<RefreshToken> findByUserId(UserId userId);

    /**
     * Find all valid (non-revoked, non-expired) tokens for a user
     */
    List<RefreshToken> findValidTokensByUserId(UserId userId);

    /**
     * Delete token
     */
    void delete(RefreshToken token);

    /**
     * Delete all tokens for a user
     */
    void deleteByUserId(UserId userId);

    /**
     * Delete all expired tokens (for cleanup)
     */
    int deleteExpiredTokens();

    /**
     * Revoke all tokens for a user
     */
    void revokeAllTokensForUser(UserId userId);
}
