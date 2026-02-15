package com.example.auth_service.application.command;

import com.example.auth_service.domain.model.token.RefreshToken;
import com.example.auth_service.domain.model.token.valueobject.TokenValue;
import com.example.auth_service.domain.repository.RefreshTokenRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Command Handler for LogoutCommand
 * Orchestrates logout use case (token revocation)
 */
@Service
public class LogoutCommandHandler {

    private final RefreshTokenRepository tokenRepository;

    public LogoutCommandHandler(RefreshTokenRepository tokenRepository) {
        this.tokenRepository = tokenRepository;
    }

    @Transactional
    public void handle(LogoutCommand command) {
        // 1. Find refresh token
        RefreshToken token = tokenRepository.findByTokenValue(
            TokenValue.of(command.getRefreshToken())
        ).orElseThrow(() -> new IllegalArgumentException("Invalid refresh token"));

        // 2. Revoke token
        token.revoke();

        // 3. Save revoked token
        tokenRepository.save(token);
    }
}
