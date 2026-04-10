package com.example.auth_service.domain.model.user;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import com.example.auth_service.domain.event.DomainEvent;
import com.example.auth_service.domain.model.role.valueobject.RoleId;
import com.example.auth_service.domain.model.user.valueobject.AccountStatus;
import com.example.auth_service.domain.model.user.valueobject.Email;
import com.example.auth_service.domain.model.user.valueobject.Password;
import com.example.auth_service.domain.model.user.valueobject.PersonName;
import com.example.auth_service.domain.model.user.valueobject.UserId;
import com.example.auth_service.domain.model.user.valueobject.Username;

import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.ToString;

/**
 * User Aggregate Root
 * Rich domain model with encapsulated business logic
 * This is the main entry point for all user-related operations
 */
@Getter
@EqualsAndHashCode(onlyExplicitlyIncluded = true)
@ToString(of = {"id", "username", "email", "accountStatus"})
public class User {

    @EqualsAndHashCode.Include
    private UserId id;
    private Username username;
    private Email email;
    private Password password;
    private PersonName personName;
    private AccountStatus accountStatus;
    private Set<RoleId> roleIds;
    private int tokenVersion; // Incremented to invalidate ALL tokens for this user at once
    private Instant createdAt;
    private Instant updatedAt;

    // Domain events that occurred during this aggregate's lifecycle
    private final List<DomainEvent> domainEvents = new ArrayList<>();

    
    private User() {
        this.roleIds = new HashSet<>();
    }

    /**
     * Factory method: Create new user (for registration)
     */
    public static User create(
        Username username,
        Email email,
        Password password,
        PersonName personName
    ) {
        User user = new User();
        user.username = username;
        user.email = email;
        user.password = password;
        user.personName = personName;
        user.accountStatus = AccountStatus.createActive();
        user.tokenVersion = 1; // Start at version 1
        user.createdAt = Instant.now();
        user.updatedAt = Instant.now();
        user.roleIds = new HashSet<>();

        // Raise domain event
        user.addDomainEvent(new UserCreatedEvent(
            user.username.getValue(),
            user.email.getValue(),
            user.createdAt
        ));

        return user;
    }

    /**
     * Factory method: Reconstitute user from persistence
     */
    public static User reconstitute(
        UserId id,
        Username username,
        Email email,
        Password password,
        PersonName personName,
        AccountStatus accountStatus,
        Set<RoleId> roleIds,
        int tokenVersion,
        Instant createdAt,
        Instant updatedAt
    ) {
        User user = new User();
        user.id = id;
        user.username = username;
        user.email = email;
        user.password = password;
        user.personName = personName;
        user.accountStatus = accountStatus;
        user.roleIds = new HashSet<>(roleIds);
        user.tokenVersion = tokenVersion;
        user.createdAt = createdAt;
        user.updatedAt = updatedAt;
        return user;
    }

    /**
     * Business Logic: Authenticate user with password
     */
    public boolean authenticate(Password rawPassword, PasswordEncoder encoder) {
        if (!accountStatus.isActive()) {
            throw new IllegalStateException("Account is not active");
        }

        boolean matches = encoder.matches(rawPassword.getValue(), this.password.getValue());

        if (matches) {
            this.recordLogin();
        }

        return matches;
    }

    /**
     * Business Logic: Record successful login
     */
    public void recordLogin() {
        this.accountStatus = accountStatus.withLastLogin(Instant.now());
        this.updatedAt = Instant.now();

        // Raise domain event
        this.addDomainEvent(new UserLoggedInEvent(
            this.id.getValue(),
            this.username.getValue(),
            Instant.now()
        ));
    }

    /**
     * Business Logic: Change password
     */
    public void changePassword(Password oldPassword, Password newPassword, PasswordEncoder encoder) {
        if (!encoder.matches(oldPassword.getValue(), this.password.getValue())) {
            throw new IllegalArgumentException("Old password is incorrect");
        }

        if (newPassword.needsEncoding()) {
            this.password = Password.createEncoded(encoder.encode(newPassword.getValue()));
        } else {
            this.password = newPassword;
        }

        this.updatedAt = Instant.now();

        // Raise domain event
        this.addDomainEvent(new PasswordChangedEvent(
            this.id.getValue(),
            this.username.getValue(),
            Instant.now()
        ));
    }

    /**
     * Business Logic: Update email
     */
    public void updateEmail(Email newEmail) {
        if (this.email.equals(newEmail)) {
            return; // No change
        }

        Email oldEmail = this.email;
        this.email = newEmail;
        this.updatedAt = Instant.now();

        // Raise domain event
        this.addDomainEvent(new EmailChangedEvent(
            this.id.getValue(),
            oldEmail.getValue(),
            newEmail.getValue(),
            Instant.now()
        ));
    }

    /**
     * Business Logic: Update person name
     */
    public void updatePersonName(PersonName newPersonName) {
        this.personName = newPersonName;
        this.updatedAt = Instant.now();
    }

    /**
     * Business Logic: Lock account
     */
    public void lock() {
        this.accountStatus = accountStatus.lock();
        this.updatedAt = Instant.now();

        // Raise domain event
        this.addDomainEvent(new AccountLockedEvent(
            this.id.getValue(),
            this.username.getValue(),
            Instant.now()
        ));
    }

    /**
     * Business Logic: Unlock account
     */
    public void unlock() {
        this.accountStatus = accountStatus.unlock();
        this.updatedAt = Instant.now();

        // Raise domain event
        this.addDomainEvent(new AccountUnlockedEvent(
            this.id.getValue(),
            this.username.getValue(),
            Instant.now()
        ));
    }

    /**
     * Business Logic: Disable account
     */
    public void disable() {
        this.accountStatus = accountStatus.disable();
        this.updatedAt = Instant.now();

        // Raise domain event
        this.addDomainEvent(new AccountDisabledEvent(
            this.id.getValue(),
            this.username.getValue(),
            Instant.now()
        ));
    }

    /**
     * Business Logic: Enable account
     */
    public void enable() {
        this.accountStatus = accountStatus.enable();
        this.updatedAt = Instant.now();

        // Raise domain event
        this.addDomainEvent(new AccountEnabledEvent(
            this.id.getValue(),
            this.username.getValue(),
            Instant.now()
        ));
    }

    /**
     * Business Logic: Assign role to user
     */
    public void assignRole(RoleId roleId) {
        if (this.roleIds.contains(roleId)) {
            return; // Already has this role
        }

        this.roleIds.add(roleId);
        this.updatedAt = Instant.now();

        // Raise domain event
        this.addDomainEvent(new RoleAssignedEvent(
            this.id.getValue(),
            roleId.getValue(),
            Instant.now()
        ));
    }

    /**
     * Business Logic: Remove role from user
     */
    public void removeRole(RoleId roleId) {
        if (!this.roleIds.contains(roleId)) {
            return; // Doesn't have this role
        }

        this.roleIds.remove(roleId);
        this.updatedAt = Instant.now();

        // Raise domain event
        this.addDomainEvent(new RoleRemovedEvent(
            this.id.getValue(),
            roleId.getValue(),
            Instant.now()
        ));
    }

    /**
     * Business Logic: Check if user has specific role
     */
    public boolean hasRole(RoleId roleId) {
        return this.roleIds.contains(roleId);
    }

    /**
     * Business Logic: Encode password if needed
     */
    public void encodePasswordIfNeeded(PasswordEncoder encoder) {
        if (this.password.needsEncoding()) {
            String encoded = encoder.encode(this.password.getValue());
            this.password = Password.createEncoded(encoded);
        }
    }

    /**
     * Check if account is active
     */
    public boolean isActive() {
        return accountStatus.isActive();
    }

    // Custom getter for roleIds to return unmodifiable set
    public Set<RoleId> getRoleIds() {
        return Collections.unmodifiableSet(roleIds);
    }

    // Public setter for ID (used by infrastructure layer after persistence)
    public void setId(UserId id) {
        if (this.id != null) {
            throw new IllegalStateException("User ID is already set");
        }
        this.id = id;
    }

    // Domain events management
    private void addDomainEvent(DomainEvent event) {
        this.domainEvents.add(event);
    }

    public List<DomainEvent> getDomainEvents() {
        return Collections.unmodifiableList(domainEvents);
    }

    public void clearDomainEvents() {
        this.domainEvents.clear();
    }

    /**
     * Business Logic: Increment tokenVersion to invalidate ALL active JWT tokens for this user.
     * Use this on password change, security breach, or admin-forced revocation.
     */
    public void incrementTokenVersion() {
        this.tokenVersion++;
        this.updatedAt = Instant.now();
    }

    /**
     * Password encoder interface (to be implemented by infrastructure)
     */
    public interface PasswordEncoder {
        String encode(String rawPassword);
        boolean matches(String rawPassword, String encodedPassword);
    }

    // Nested classes for domain events (will be moved to separate files)
    @Getter
    public static class UserCreatedEvent extends DomainEvent {
        private final String username;
        private final String email;

        public UserCreatedEvent(String username, String email, Instant occurredOn) {
            super(occurredOn);
            this.username = username;
            this.email = email;
        }
    }

    @Getter
    public static class UserLoggedInEvent extends DomainEvent {
        private final Long userId;
        private final String username;

        public UserLoggedInEvent(Long userId, String username, Instant occurredOn) {
            super(occurredOn);
            this.userId = userId;
            this.username = username;
        }
    }

    @Getter
    public static class PasswordChangedEvent extends DomainEvent {
        private final Long userId;
        private final String username;

        public PasswordChangedEvent(Long userId, String username, Instant occurredOn) {
            super(occurredOn);
            this.userId = userId;
            this.username = username;
        }
    }

    @Getter
    public static class EmailChangedEvent extends DomainEvent {
        private final Long userId;
        private final String oldEmail;
        private final String newEmail;

        public EmailChangedEvent(Long userId, String oldEmail, String newEmail, Instant occurredOn) {
            super(occurredOn);
            this.userId = userId;
            this.oldEmail = oldEmail;
            this.newEmail = newEmail;
        }
    }

    @Getter
    public static class AccountLockedEvent extends DomainEvent {
        private final Long userId;
        private final String username;

        public AccountLockedEvent(Long userId, String username, Instant occurredOn) {
            super(occurredOn);
            this.userId = userId;
            this.username = username;
        }
    }

    @Getter
    public static class AccountUnlockedEvent extends DomainEvent {
        private final Long userId;
        private final String username;

        public AccountUnlockedEvent(Long userId, String username, Instant occurredOn) {
            super(occurredOn);
            this.userId = userId;
            this.username = username;
        }
    }

    @Getter
    public static class AccountDisabledEvent extends DomainEvent {
        private final Long userId;
        private final String username;

        public AccountDisabledEvent(Long userId, String username, Instant occurredOn) {
            super(occurredOn);
            this.userId = userId;
            this.username = username;
        }
    }

    @Getter
    public static class AccountEnabledEvent extends DomainEvent {
        private final Long userId;
        private final String username;

        public AccountEnabledEvent(Long userId, String username, Instant occurredOn) {
            super(occurredOn);
            this.userId = userId;
            this.username = username;
        }
    }

    @Getter
    public static class RoleAssignedEvent extends DomainEvent {
        private final Long userId;
        private final Long roleId;

        public RoleAssignedEvent(Long userId, Long roleId, Instant occurredOn) {
            super(occurredOn);
            this.userId = userId;
            this.roleId = roleId;
        }
    }

    @Getter
    public static class RoleRemovedEvent extends DomainEvent {
        private final Long userId;
        private final Long roleId;

        public RoleRemovedEvent(Long userId, Long roleId, Instant occurredOn) {
            super(occurredOn);
            this.userId = userId;
            this.roleId = roleId;
        }
    }
}
