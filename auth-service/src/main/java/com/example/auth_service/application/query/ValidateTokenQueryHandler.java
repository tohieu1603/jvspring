package com.example.auth_service.application.query;

import com.example.auth_service.infrastructure.security.JwtTokenProvider;
import org.springframework.stereotype.Service;

/**
 * Query Handler for ValidateTokenQuery
 */
@Service
public class ValidateTokenQueryHandler {

    private final JwtTokenProvider jwtTokenProvider;

    public ValidateTokenQueryHandler(JwtTokenProvider jwtTokenProvider) {
        this.jwtTokenProvider = jwtTokenProvider;
    }

    public boolean handle(ValidateTokenQuery query) {
        return jwtTokenProvider.validateToken(query.getToken());
    }
}
