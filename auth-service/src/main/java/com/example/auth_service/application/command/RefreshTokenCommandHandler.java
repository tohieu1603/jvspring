package com.example.auth_service.application.command;

import com.example.auth_service.application.dto.AuthResponseDTO;
import com.example.auth_service.domain.model.user.User;
import com.example.auth_service.domain.model.token.RefreshToken;
import com.example.auth_service.domain.model.token.valueobject.TokenValue;
import com.example.auth_service.domain.repository.UserRepository;
import com.example.auth_service.domain.repository.RefreshTokenRepository;
import com.example.auth_service.domain.service.TokenDomainService;
import com.example.auth_service.infrastructure.security.JwtTokenProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Command Handler for RefreshTokenCommand
 * Orchestrates token refresh use case
 */
@Service
public class RefreshTokenCommandHandler {

    private final UserRepository userRepository;
    private final RefreshTokenRepository tokenRepository;
    private final TokenDomainService tokenDomainService;
    private final JwtTokenProvider jwtTokenProvider;

    @Value("${jwt.refresh-token-expiry-days:7}")
    private int refreshTokenExpiryDays;

    public RefreshTokenCommandHandler(
        UserRepository userRepository,
        RefreshTokenRepository tokenRepository,
        TokenDomainService tokenDomainService,
        JwtTokenProvider jwtTokenProvider
    ) {
        this.userRepository = userRepository;
        this.tokenRepository = tokenRepository;
        this.tokenDomainService = tokenDomainService;
        this.jwtTokenProvider = jwtTokenProvider;
    }

    @Transactional
    public AuthResponseDTO handle(RefreshTokenCommand command) {
        // 1. Find refresh token
        RefreshToken oldToken = tokenRepository.findByTokenValue(
            TokenValue.of(command.getRefreshToken())
        ).orElseThrow(() -> new IllegalArgumentException("Invalid refresh token"));

        // 2. Verify token validity
        oldToken.verifyValidity();

        // 3. Find user
        User user = userRepository.findById(oldToken.getUserId())
            .orElseThrow(() -> new IllegalArgumentException("User not found"));

        // 4. Validate account is active
        if (!user.isActive()) {
            throw new IllegalArgumentException("User account is not active");
        }

        // 5. Rotate token (revoke old, create new)
        RefreshToken newToken = tokenDomainService.rotateRefreshToken(
            oldToken,
            refreshTokenExpiryDays
        );

        tokenRepository.save(oldToken);  // Save revoked token
        newToken = tokenRepository.save(newToken);  // Save new token

        // 6. Generate new JWT access token
        String accessToken = jwtTokenProvider.generateToken(user);

        // 7. Build response
        return AuthResponseDTO.builder()
            .accessToken(accessToken)
            .refreshToken(newToken.getTokenValue().getValue())
            .tokenType("Bearer")
            .expiresIn(jwtTokenProvider.getExpirationTime())
            .userId(user.getId().getValue())
            .username(user.getUsername().getValue())
            .email(user.getEmail().getValue())
            .build();
    }
}
