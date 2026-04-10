package com.example.auth_service.application.command;

import com.example.auth_service.application.common.Command;

/**
 * Command for user logout — revokes the refresh token in DB and
 * blacklists the access token in Redis + DB so it cannot be reused
 * for the remainder of its (now 15-min) lifetime.
 */
public class LogoutCommand implements Command<Void> {

    private final String refreshToken;

    /**
     * Raw JWT access token (optional).
     * When provided, the token is added to the blacklist immediately.
     * When null, only the refresh token is revoked (backward-compatible).
     */
    private final String accessToken;

    public LogoutCommand(String refreshToken, String accessToken) {
        this.refreshToken = refreshToken;
        this.accessToken = accessToken;
    }

    /** Backward-compatible constructor — access token blacklisting is skipped. */
    public LogoutCommand(String refreshToken) {
        this(refreshToken, null);
    }

    public String getRefreshToken() {
        return refreshToken;
    }

    public String getAccessToken() {
        return accessToken;
    }
}
