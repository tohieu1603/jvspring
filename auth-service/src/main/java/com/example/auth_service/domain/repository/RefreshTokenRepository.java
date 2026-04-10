package com.example.auth_service.domain.repository;

import com.example.auth_service.domain.model.token.RefreshToken;
import com.example.auth_service.domain.model.token.valueobject.TokenFamily;
import com.example.auth_service.domain.model.token.valueobject.TokenId;
import com.example.auth_service.domain.model.token.valueobject.TokenValue;
import com.example.auth_service.domain.model.user.valueobject.UserId;

import java.util.List;
import java.util.Optional;

/**
 * Domain Repository Interface for RefreshToken Aggregate
 */
public interface RefreshTokenRepository {

    RefreshToken save(RefreshToken token);

    Optional<RefreshToken> findById(TokenId tokenId);

    Optional<RefreshToken> findByTokenValue(TokenValue tokenValue);

    List<RefreshToken> findByUserId(UserId userId);

    List<RefreshToken> findValidTokensByUserId(UserId userId);

    /** Find all tokens in a token family (for reuse detection / family revocation) */
    List<RefreshToken> findByFamily(TokenFamily family);

    void delete(RefreshToken token);

    void deleteByUserId(UserId userId);

    int deleteExpiredTokens();

    void revokeAllTokensForUser(UserId userId);
}
