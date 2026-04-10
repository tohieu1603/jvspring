package com.example.auth_service.application.query;

import com.example.auth_service.application.common.Query;
import com.example.auth_service.application.dto.UserDTO;

/**
 * Query for getting user by ID (Read operation)
 */
public class GetUserByIdQuery implements Query<UserDTO> {

    private final Long userId;

    public GetUserByIdQuery(Long userId) {
        this.userId = userId;
    }

    public Long getUserId() {
        return userId;
    }
}
