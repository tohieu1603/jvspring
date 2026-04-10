package com.example.auth_service.application.query;

import com.example.auth_service.application.common.Query;
import com.example.auth_service.interfaces.rest.dto.TokenValidationResponse;

/**
 * Query for full 4-layer token validation (signature, expiry, blacklist, tokenVersion).
 * Used by inter-service calls that need revocation-aware validation.
 */
public class ValidateTokenFullQuery implements Query<TokenValidationResponse> {

    private final String token;

    public ValidateTokenFullQuery(String token) {
        this.token = token;
    }

    public String getToken() {
        return token;
    }
}
