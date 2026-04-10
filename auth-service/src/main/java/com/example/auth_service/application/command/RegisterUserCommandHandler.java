package com.example.auth_service.application.command;

import com.example.auth_service.application.dto.AuthResponseDTO;
import com.example.auth_service.domain.event.DomainEventPublisher;
import com.example.auth_service.domain.model.user.User;
import com.example.auth_service.domain.model.user.valueobject.*;
import com.example.auth_service.domain.model.token.RefreshToken;
import com.example.auth_service.domain.repository.UserRepository;
import com.example.auth_service.domain.repository.RefreshTokenRepository;
import com.example.auth_service.domain.service.TokenDomainService;
import com.example.auth_service.infrastructure.security.JwtTokenProvider;
import com.example.auth_service.application.common.CommandHandler;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Command Handler for RegisterUserCommand
 * Orchestrates the user registration use case
 */
@Service
public class RegisterUserCommandHandler implements CommandHandler<RegisterUserCommand, AuthResponseDTO> {

    private final UserRepository userRepository;
    private final RefreshTokenRepository tokenRepository;
    private final TokenDomainService tokenDomainService;
    private final JwtTokenProvider jwtTokenProvider;
    private final User.PasswordEncoder passwordEncoder;
    private final DomainEventPublisher eventPublisher;

    @Value("${jwt.refresh-token-expiry-days:7}")
    private int refreshTokenExpiryDays;

    public RegisterUserCommandHandler(
        UserRepository userRepository,
        RefreshTokenRepository tokenRepository,
        TokenDomainService tokenDomainService,
        JwtTokenProvider jwtTokenProvider,
        User.PasswordEncoder passwordEncoder,
        DomainEventPublisher eventPublisher
    ) {
        this.userRepository = userRepository;
        this.tokenRepository = tokenRepository;
        this.tokenDomainService = tokenDomainService;
        this.jwtTokenProvider = jwtTokenProvider;
        this.passwordEncoder = passwordEncoder;
        this.eventPublisher = eventPublisher;
    }

    @Override
    @Transactional
    public AuthResponseDTO handle(RegisterUserCommand command) {
        // 1. Check if username or email already exists
        if (userRepository.existsByUsername(Username.of(command.getUsername()))) {
            throw new IllegalArgumentException("Username already exists");
        }

        if (userRepository.existsByEmail(Email.of(command.getEmail()))) {
            throw new IllegalArgumentException("Email already exists");
        }

        // 2. Create domain objects from command
        Username username = Username.of(command.getUsername());
        Email email = Email.of(command.getEmail());
        Password password = Password.createRaw(command.getPassword());
        PersonName personName = PersonName.of(command.getFirstName(), command.getLastName());

        // 3. Create user aggregate
        User user = User.create(username, email, password, personName);

        // 4. Encode password
        user.encodePasswordIfNeeded(passwordEncoder);

        // 5. Save user (will generate ID)
        user = userRepository.save(user);

        // 6. Publish domain events
        eventPublisher.publishAll(user.getDomainEvents());
        user.clearDomainEvents();

        // 7. Create refresh token
        RefreshToken refreshToken = tokenDomainService.createRefreshTokenForUser(
            user,
            refreshTokenExpiryDays
        );
        refreshToken = tokenRepository.save(refreshToken);

        // 7. Generate JWT access token
        String accessToken = jwtTokenProvider.generateToken(user);

        // 8. Build response
        return AuthResponseDTO.builder()
            .accessToken(accessToken)
            .refreshToken(refreshToken.getTokenValue().getValue())
            .tokenType("Bearer")
            .expiresIn(jwtTokenProvider.getExpirationTime())
            .userId(user.getId().getValue())
            .username(user.getUsername().getValue())
            .email(user.getEmail().getValue())
            .build();
    }
}
