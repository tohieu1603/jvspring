package com.example.auth_service.application.query;

/**
 * Query for checking if user has permission
 */
public class CheckPermissionQuery {

    private final Long userId;
    private final String permissionName;

    public CheckPermissionQuery(Long userId, String permissionName) {
        this.userId = userId;
        this.permissionName = permissionName;
    }

    public Long getUserId() {
        return userId;
    }

    public String getPermissionName() {
        return permissionName;
    }
}
