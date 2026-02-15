package com.example.auth_service.application.query;

/**
 * Query for validating JWT token
 */
public class ValidateTokenQuery {

    private final String token;

    public ValidateTokenQuery(String token) {
        this.token = token;
    }

    public String getToken() {
        return token;
    }
}
