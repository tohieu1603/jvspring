package com.example.auth_service.domain.model.user.valueobject;

import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.ToString;

import java.time.Instant;

/**
 * Value Object representing User Account Status
 * Encapsulates all account state flags
 */
@Getter
@EqualsAndHashCode
@ToString
public class AccountStatus {

    private final boolean enabled;
    private final boolean accountNonExpired;
    private final boolean accountNonLocked;
    private final boolean credentialsNonExpired;
    private final Instant lastLogin;

    private AccountStatus(
        boolean enabled,
        boolean accountNonExpired,
        boolean accountNonLocked,
        boolean credentialsNonExpired,
        Instant lastLogin
    ) {
        this.enabled = enabled;
        this.accountNonExpired = accountNonExpired;
        this.accountNonLocked = accountNonLocked;
        this.credentialsNonExpired = credentialsNonExpired;
        this.lastLogin = lastLogin;
    }

    /**
     * Create a new active account status
     */
    public static AccountStatus createActive() {
        return new AccountStatus(true, true, true, true, null);
    }

    /**
     * Create account status with specific flags
     */
    public static AccountStatus of(
        boolean enabled,
        boolean accountNonExpired,
        boolean accountNonLocked,
        boolean credentialsNonExpired,
        Instant lastLogin
    ) {
        return new AccountStatus(
            enabled,
            accountNonExpired,
            accountNonLocked,
            credentialsNonExpired,
            lastLogin
        );
    }

    /**
     * Create disabled account status
     */
    public static AccountStatus createDisabled() {
        return new AccountStatus(false, true, true, true, null);
    }

    /**
     * Create locked account status
     */
    public static AccountStatus createLocked() {
        return new AccountStatus(true, true, false, true, null);
    }

    /**
     * Update last login time
     */
    public AccountStatus withLastLogin(Instant loginTime) {
        return new AccountStatus(
            enabled,
            accountNonExpired,
            accountNonLocked,
            credentialsNonExpired,
            loginTime
        );
    }

    /**
     * Lock the account
     */
    public AccountStatus lock() {
        return new AccountStatus(
            enabled,
            accountNonExpired,
            false,
            credentialsNonExpired,
            lastLogin
        );
    }

    /**
     * Unlock the account
     */
    public AccountStatus unlock() {
        return new AccountStatus(
            enabled,
            accountNonExpired,
            true,
            credentialsNonExpired,
            lastLogin
        );
    }

    /**
     * Disable the account
     */
    public AccountStatus disable() {
        return new AccountStatus(
            false,
            accountNonExpired,
            accountNonLocked,
            credentialsNonExpired,
            lastLogin
        );
    }

    /**
     * Enable the account
     */
    public AccountStatus enable() {
        return new AccountStatus(
            true,
            accountNonExpired,
            accountNonLocked,
            credentialsNonExpired,
            lastLogin
        );
    }

    /**
     * Check if account is active (enabled, not expired, not locked)
     */
    public boolean isActive() {
        return enabled && accountNonExpired && accountNonLocked && credentialsNonExpired;
    }
}
