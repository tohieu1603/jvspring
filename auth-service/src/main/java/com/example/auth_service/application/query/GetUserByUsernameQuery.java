package com.example.auth_service.application.query;

import com.example.auth_service.application.common.Query;
import com.example.auth_service.application.dto.UserDTO;

/**
 * Query for getting user by username (Read operation)
 */
public class GetUserByUsernameQuery implements Query<UserDTO> {

    private final String username;

    public GetUserByUsernameQuery(String username) {
        this.username = username;
    }

    public String getUsername() {
        return username;
    }
}
