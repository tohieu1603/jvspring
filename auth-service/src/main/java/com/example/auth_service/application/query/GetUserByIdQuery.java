package com.example.auth_service.application.query;

/**
 * Query for getting user by ID (Read operation)
 */
public class GetUserByIdQuery {

    private final Long userId;

    public GetUserByIdQuery(Long userId) {
        this.userId = userId;
    }

    public Long getUserId() {
        return userId;
    }
}
