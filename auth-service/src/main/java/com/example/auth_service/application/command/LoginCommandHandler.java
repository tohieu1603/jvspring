package com.example.auth_service.application.command;

import com.example.auth_service.application.dto.AuthResponseDTO;
import com.example.auth_service.domain.model.user.User;
import com.example.auth_service.domain.model.user.valueobject.Password;
import com.example.auth_service.domain.model.user.valueobject.Username;
import com.example.auth_service.domain.model.token.RefreshToken;
import com.example.auth_service.domain.repository.UserRepository;
import com.example.auth_service.domain.repository.RefreshTokenRepository;
import com.example.auth_service.domain.service.AuthenticationDomainService;
import com.example.auth_service.domain.service.TokenDomainService;
import com.example.auth_service.infrastructure.security.JwtTokenProvider;
import com.example.auth_service.application.common.CommandHandler;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Command Handler for LoginCommand
 * Orchestrates the user authentication use case
 */
@Service
public class LoginCommandHandler implements CommandHandler<LoginCommand, AuthResponseDTO> {

    private final UserRepository userRepository;
    private final RefreshTokenRepository tokenRepository;
    private final AuthenticationDomainService authenticationService;
    private final TokenDomainService tokenDomainService;
    private final JwtTokenProvider jwtTokenProvider;
    private final User.PasswordEncoder passwordEncoder;

    @Value("${jwt.refresh-token-expiry-days:7}")
    private int refreshTokenExpiryDays;

    public LoginCommandHandler(
        UserRepository userRepository,
        RefreshTokenRepository tokenRepository,
        AuthenticationDomainService authenticationService,
        TokenDomainService tokenDomainService,
        JwtTokenProvider jwtTokenProvider,
        User.PasswordEncoder passwordEncoder
    ) {
        this.userRepository = userRepository;
        this.tokenRepository = tokenRepository;
        this.authenticationService = authenticationService;
        this.tokenDomainService = tokenDomainService;
        this.jwtTokenProvider = jwtTokenProvider;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    @Transactional
    public AuthResponseDTO handle(LoginCommand command) {
        // 1. Find user by username
        User user = userRepository.findByUsername(Username.of(command.getUsername()))
            .orElseThrow(() -> new IllegalArgumentException("Invalid username or password"));

        // 2. Validate account is active
        authenticationService.validateAccountForAuthentication(user);

        // 3. Authenticate with password
        Password rawPassword = Password.createRaw(command.getPassword());
        boolean authenticated = user.authenticate(rawPassword, passwordEncoder);

        if (!authenticated) {
            throw new IllegalArgumentException("Invalid username or password");
        }

        // 4. Record login
        user.recordLogin();
        userRepository.save(user);

        // 5. Create refresh token
        RefreshToken refreshToken = tokenDomainService.createRefreshTokenForUser(
            user,
            refreshTokenExpiryDays
        );
        refreshToken = tokenRepository.save(refreshToken);

        // 6. Generate JWT access token
        String accessToken = jwtTokenProvider.generateToken(user);

        // 7. Build response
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
