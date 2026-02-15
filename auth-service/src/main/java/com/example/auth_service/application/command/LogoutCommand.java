package com.example.auth_service.application.command;

/**
 * Command for user logout (revokes token)
 */
public class LogoutCommand {

    private final String refreshToken;

    public LogoutCommand(String refreshToken) {
        this.refreshToken = refreshToken;
    }

    public String getRefreshToken() {
        return refreshToken;
    }
}
