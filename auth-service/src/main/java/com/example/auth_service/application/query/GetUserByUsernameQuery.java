package com.example.auth_service.application.query;

/**
 * Query for getting user by username (Read operation)
 */
public class GetUserByUsernameQuery {

    private final String username;

    public GetUserByUsernameQuery(String username) {
        this.username = username;
    }

    public String getUsername() {
        return username;
    }
}
