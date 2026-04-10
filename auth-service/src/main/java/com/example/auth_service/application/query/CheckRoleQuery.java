package com.example.auth_service.application.query;

import com.example.auth_service.application.common.Query;

/**
 * Query for checking if user has role
 */
public class CheckRoleQuery implements Query<Boolean> {

    private final Long userId;
    private final String roleName;

    public CheckRoleQuery(Long userId, String roleName) {
        this.userId = userId;
        this.roleName = roleName;
    }

    public Long getUserId() {
        return userId;
    }

    public String getRoleName() {
        return roleName;
    }
}
