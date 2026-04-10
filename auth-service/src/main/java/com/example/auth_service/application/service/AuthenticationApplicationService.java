package com.example.auth_service.application.service;

import com.example.auth_service.application.command.*;
import com.example.auth_service.application.dto.AuthResponseDTO;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Application Service for Authentication command (write) use cases.
 * Orchestrates commands, domain logic, and event publishing.
 * This is the facade that controllers/APIs should use for write operations.
 */
@Service
public class AuthenticationApplicationService {

    private final RegisterUserCommandHandler registerHandler;
    private final LoginCommandHandler loginHandler;
    private final RefreshTokenCommandHandler refreshHandler;
    private final LogoutCommandHandler logoutHandler;
    private final RevokeAllUserTokensCommandHandler revokeAllHandler;

    public AuthenticationApplicationService(
        RegisterUserCommandHandler registerHandler,
        LoginCommandHandler loginHandler,
        RefreshTokenCommandHandler refreshHandler,
        LogoutCommandHandler logoutHandler,
        RevokeAllUserTokensCommandHandler revokeAllHandler
    ) {
        this.registerHandler = registerHandler;
        this.loginHandler = loginHandler;
        this.refreshHandler = refreshHandler;
        this.logoutHandler = logoutHandler;
        this.revokeAllHandler = revokeAllHandler;
    }

    /** Register a new user. */
    @Transactional
    public AuthResponseDTO register(RegisterUserCommand command) {
        return registerHandler.handle(command);
    }

    /** Authenticate user and return tokens. */
    @Transactional
    public AuthResponseDTO login(LoginCommand command) {
        return loginHandler.handle(command);
    }

    /** Refresh access token. */
    @Transactional
    public AuthResponseDTO refreshToken(RefreshTokenCommand command) {
        return refreshHandler.handle(command);
    }

    /** Logout user — revokes refresh token and blacklists access token. */
    @Transactional
    public void logout(LogoutCommand command) {
        logoutHandler.handle(command);
    }

    /**
     * Revoke ALL active tokens for a user by incrementing tokenVersion.
     * Any JWT carrying an older version is rejected on next validation.
     */
    @Transactional
    public void revokeAllUserTokens(RevokeAllUserTokensCommand command) {
        revokeAllHandler.handle(command);
    }

}
