package com.example.auth_service.application.command;

import com.example.auth_service.application.common.CommandHandler;
import com.example.auth_service.domain.model.token.RefreshToken;
import com.example.auth_service.domain.model.token.valueobject.RevokedReason;
import com.example.auth_service.domain.model.token.valueobject.TokenValue;
import com.example.auth_service.domain.repository.RefreshTokenRepository;
import com.example.auth_service.infrastructure.security.JwtTokenProvider;
import com.example.auth_service.infrastructure.security.TokenBlacklistService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;

/**
 * Command Handler for LogoutCommand.
 * Revokes the refresh token in the DB and, when an access token is supplied,
 * blacklists it in Redis + DB so it is immediately invalid for its remaining lifetime.
 */
@Slf4j
@Service
public class LogoutCommandHandler implements CommandHandler<LogoutCommand, Void> {

    private final RefreshTokenRepository tokenRepository;
    private final TokenBlacklistService tokenBlacklistService;
    private final JwtTokenProvider jwtTokenProvider;

    public LogoutCommandHandler(
        RefreshTokenRepository tokenRepository,
        TokenBlacklistService tokenBlacklistService,
        JwtTokenProvider jwtTokenProvider
    ) {
        this.tokenRepository = tokenRepository;
        this.tokenBlacklistService = tokenBlacklistService;
        this.jwtTokenProvider = jwtTokenProvider;
    }

    @Override
    @Transactional
    public Void handle(LogoutCommand command) {
        // 1. Find and revoke refresh token in DB
        RefreshToken token = tokenRepository.findByTokenValue(
            TokenValue.of(command.getRefreshToken())
        ).orElseThrow(() -> new IllegalArgumentException("Invalid refresh token"));

        token.revoke(RevokedReason.USER_INITIATED);
        tokenRepository.save(token);

        // 2. Blacklist access token so it cannot be reused for its remaining lifetime.
        //    Access token is optional for backward compatibility; skip when absent.
        if (command.getAccessToken() != null && !command.getAccessToken().isBlank()) {
            blacklistAccessToken(command.getAccessToken(), token.getUserId().getValue());
        }

        return null;
    }

    /** Extract jti + expiry from the JWT and write to the blacklist. */
    private void blacklistAccessToken(String accessToken, Long userId) {
        try {
            // Verify the token is structurally valid before attempting to parse claims
            if (!jwtTokenProvider.validateToken(accessToken)) {
                log.debug("Access token already invalid/expired at logout — skipping blacklist");
                return;
            }

            String tokenId = jwtTokenProvider.extractTokenId(accessToken);
            Instant expiresAt = jwtTokenProvider.extractExpiration(accessToken);

            if (tokenId == null) {
                log.debug("Access token has no jti claim (legacy token) — skipping blacklist");
                return;
            }

            tokenBlacklistService.revokeToken(tokenId, userId, expiresAt, "LOGOUT");
        } catch (Exception e) {
            // Non-fatal: refresh token is already revoked; blacklist failure is best-effort
            log.warn("Could not blacklist access token on logout: {}", e.getMessage());
        }
    }
}
