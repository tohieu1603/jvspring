package com.example.auth_service.application.service;

import com.example.auth_service.application.command.*;
import com.example.auth_service.application.dto.AuthResponseDTO;
import com.example.auth_service.domain.event.DomainEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Application Service for Authentication use cases
 * Orchestrates commands, domain logic, and event publishing
 * This is the facade that controllers/APIs should use
 */
@Service
public class AuthenticationApplicationService {

    private final RegisterUserCommandHandler registerHandler;
    private final LoginCommandHandler loginHandler;
    private final RefreshTokenCommandHandler refreshHandler;
    private final LogoutCommandHandler logoutHandler;
    private final DomainEventPublisher eventPublisher;

    public AuthenticationApplicationService(
        RegisterUserCommandHandler registerHandler,
        LoginCommandHandler loginHandler,
        RefreshTokenCommandHandler refreshHandler,
        LogoutCommandHandler logoutHandler,
        DomainEventPublisher eventPublisher
    ) {
        this.registerHandler = registerHandler;
        this.loginHandler = loginHandler;
        this.refreshHandler = refreshHandler;
        this.logoutHandler = logoutHandler;
        this.eventPublisher = eventPublisher;
    }

    /**
     * Register a new user
     */
    @Transactional
    public AuthResponseDTO register(RegisterUserCommand command) {
        // Execute command
        AuthResponseDTO response = registerHandler.handle(command);

        // Domain events are published automatically via repository save
        // or manually if needed
        return response;
    }

    /**
     * Authenticate user and return tokens
     */
    @Transactional
    public AuthResponseDTO login(LoginCommand command) {
        return loginHandler.handle(command);
    }

    /**
     * Refresh access token
     */
    @Transactional
    public AuthResponseDTO refreshToken(RefreshTokenCommand command) {
        return refreshHandler.handle(command);
    }

    /**
     * Logout user (revoke token)
     */
    @Transactional
    public void logout(LogoutCommand command) {
        logoutHandler.handle(command);
    }
}
