package com.example.auth_service.application.query;

import com.example.auth_service.application.common.Query;

/**
 * Query for validating JWT token
 */
public class ValidateTokenQuery implements Query<Boolean> {

    private final String token;

    public ValidateTokenQuery(String token) {
        this.token = token;
    }

    public String getToken() {
        return token;
    }
}
