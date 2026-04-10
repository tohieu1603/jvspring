package com.example.auth_service.application.query;

import com.example.auth_service.application.common.QueryHandler;
import com.example.auth_service.domain.model.user.User;
import com.example.auth_service.domain.model.user.valueobject.UserId;
import com.example.auth_service.domain.repository.UserRepository;
import com.example.auth_service.infrastructure.security.JwtTokenProvider;
import com.example.auth_service.infrastructure.security.TokenBlacklistService;
import com.example.auth_service.interfaces.rest.dto.TokenValidationResponse;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Query Handler for ValidateTokenFullQuery.
 * Performs full 4-layer token validation:
 *  1. JWT signature valid?
 *  2. JWT not expired?
 *  3. Token not in blacklist (Redis → DB fallback)?
 *  4. tokenVersion in JWT matches user's current version?
 */
@Service
@Transactional(readOnly = true)
public class ValidateTokenFullQueryHandler implements QueryHandler<ValidateTokenFullQuery, TokenValidationResponse> {

    private final JwtTokenProvider jwtTokenProvider;
    private final TokenBlacklistService tokenBlacklistService;
    private final UserRepository userRepository;

    public ValidateTokenFullQueryHandler(
        JwtTokenProvider jwtTokenProvider,
        TokenBlacklistService tokenBlacklistService,
        UserRepository userRepository
    ) {
        this.jwtTokenProvider = jwtTokenProvider;
        this.tokenBlacklistService = tokenBlacklistService;
        this.userRepository = userRepository;
    }

    @Override
    public TokenValidationResponse handle(ValidateTokenFullQuery query) {
        String token = query.getToken();

        // Layer 1 & 2: signature + expiry
        if (!jwtTokenProvider.validateToken(token)) {
            return TokenValidationResponse.builder()
                .valid(false)
                .reason("SIGNATURE_INVALID_OR_EXPIRED")
                .build();
        }

        Long userId = jwtTokenProvider.extractUserId(token);

        // Layer 3: blacklist check
        String tokenId = jwtTokenProvider.extractTokenId(token);
        if (tokenId != null && tokenBlacklistService.isTokenRevoked(tokenId)) {
            return TokenValidationResponse.builder()
                .valid(false)
                .userId(userId)
                .reason("BLACKLISTED")
                .build();
        }

        // Layer 4: tokenVersion check
        int jwtVersion = jwtTokenProvider.extractTokenVersion(token);
        User user = userRepository.findById(UserId.of(userId)).orElse(null);
        if (user == null) {
            return TokenValidationResponse.builder()
                .valid(false)
                .userId(userId)
                .reason("USER_NOT_FOUND")
                .build();
        }
        if (jwtVersion != user.getTokenVersion()) {
            return TokenValidationResponse.builder()
                .valid(false)
                .userId(userId)
                .reason("VERSION_MISMATCH")
                .build();
        }

        return TokenValidationResponse.builder()
            .valid(true)
            .userId(userId)
            .build();
    }
}
