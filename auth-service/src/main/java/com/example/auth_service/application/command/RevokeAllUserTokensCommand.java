package com.example.auth_service.application.command;

import com.example.auth_service.application.common.Command;

/**
 * Command to revoke ALL active tokens for a user at once.
 * Triggers a tokenVersion increment on the User, making every previously
 * issued JWT immediately invalid when validated against the current version.
 *
 * Use cases: password change, security breach, admin-forced sign-out.
 */
public class RevokeAllUserTokensCommand implements Command<Void> {

    private final Long userId;

    /**
     * Reason forwarded to the audit trail.
     * Examples: PASSWORD_CHANGE, SECURITY_BREACH, ADMIN_REVOKE
     */
    private final String reason;

    public RevokeAllUserTokensCommand(Long userId, String reason) {
        this.userId = userId;
        this.reason = reason;
    }

    public Long getUserId() {
        return userId;
    }

    public String getReason() {
        return reason;
    }
}
