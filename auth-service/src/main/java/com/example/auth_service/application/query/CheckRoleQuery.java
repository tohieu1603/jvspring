package com.example.auth_service.application.query;

/**
 * Query for checking if user has role
 */
public class CheckRoleQuery {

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
