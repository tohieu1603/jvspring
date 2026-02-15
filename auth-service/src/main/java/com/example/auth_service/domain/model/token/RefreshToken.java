package com.example.auth_service.domain.model.token;

import com.example.auth_service.domain.event.DomainEvent;
import com.example.auth_service.domain.model.token.valueobject.TokenExpiry;
import com.example.auth_service.domain.model.token.valueobject.TokenId;
import com.example.auth_service.domain.model.token.valueobject.TokenValue;
import com.example.auth_service.domain.model.user.valueobject.UserId;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.ToString;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * RefreshToken Aggregate Root
 * Manages refresh token lifecycle with business rules
 */
@Getter
@EqualsAndHashCode(onlyExplicitlyIncluded = true)
@ToString(of = {"id", "userId", "expiry", "revoked"})
public class RefreshToken {

    @EqualsAndHashCode.Include
    private TokenId id;
    private TokenValue tokenValue;
    private UserId userId;
    private TokenExpiry expiry;
    private boolean revoked;
    private Instant createdAt;
    private Instant revokedAt;

    // Domain events
    private final List<DomainEvent> domainEvents = new ArrayList<>();

    // Private constructor
    private RefreshToken() {
        this.revoked = false;
    }

    /**
     * Factory method: Create new refresh token
     */
    public static RefreshToken create(
        UserId userId,
        int expiryDays
    ) {
        RefreshToken token = new RefreshToken();
        token.tokenValue = TokenValue.generate();
        token.userId = userId;
        token.expiry = TokenExpiry.fromDaysFromNow(expiryDays);
        token.revoked = false;
        token.createdAt = Instant.now();

        // Raise domain event
        token.addDomainEvent(new TokenCreatedEvent(
            userId.getValue(),
            token.expiry.getExpiryDate(),
            token.createdAt
        ));

        return token;
    }

    /**
     * Factory method: Reconstitute from persistence
     */
    public static RefreshToken reconstitute(
        TokenId id,
        TokenValue tokenValue,
        UserId userId,
        TokenExpiry expiry,
        boolean revoked,
        Instant createdAt,
        Instant revokedAt
    ) {
        RefreshToken token = new RefreshToken();
        token.id = id;
        token.tokenValue = tokenValue;
        token.userId = userId;
        token.expiry = expiry;
        token.revoked = revoked;
        token.createdAt = createdAt;
        token.revokedAt = revokedAt;
        return token;
    }

    /**
     * Business Logic: Verify token validity
     * Throws exception if invalid
     */
    public void verifyValidity() {
        if (revoked) {
            throw new TokenRevokedException("Token has been revoked");
        }

        if (expiry.isExpired()) {
            throw new TokenExpiredException(
                "Token expired at " + expiry.getExpiryDate()
            );
        }
    }

    /**
     * Business Logic: Check if token is valid
     * Returns boolean without throwing exception
     */
    public boolean isValid() {
        return !revoked && expiry.isValid();
    }

    /**
     * Business Logic: Revoke token
     */
    public void revoke() {
        if (revoked) {
            return; // Already revoked
        }

        this.revoked = true;
        this.revokedAt = Instant.now();

        // Raise domain event
        this.addDomainEvent(new TokenRevokedEvent(
            this.id.getValue(),
            this.userId.getValue(),
            this.revokedAt
        ));
    }

    /**
     * Business Logic: Check if token belongs to user
     */
    public boolean belongsTo(UserId userId) {
        return this.userId.equals(userId);
    }

    /**
     * Business Logic: Check if token will expire soon
     */
    public boolean willExpireSoon(long seconds) {
        return expiry.willExpireWithin(seconds);
    }

    /**
     * Business Logic: Get remaining validity time
     */
    public long getRemainingSeconds() {
        if (!isValid()) {
            return 0;
        }
        return expiry.getRemainingSeconds();
    }

    // Public setter for ID (used by infrastructure layer)
    public void setId(TokenId id) {
        if (this.id != null) {
            throw new IllegalStateException("Token ID is already set");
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

    // Custom Exceptions
    public static class TokenRevokedException extends RuntimeException {
        public TokenRevokedException(String message) {
            super(message);
        }
    }

    public static class TokenExpiredException extends RuntimeException {
        public TokenExpiredException(String message) {
            super(message);
        }
    }

    // Domain Events
    @Getter
    public static class TokenCreatedEvent extends DomainEvent {
        private final Long userId;
        private final Instant expiryDate;

        public TokenCreatedEvent(Long userId, Instant expiryDate, Instant occurredOn) {
            super(occurredOn);
            this.userId = userId;
            this.expiryDate = expiryDate;
        }
    }

    @Getter
    public static class TokenRevokedEvent extends DomainEvent {
        private final Long tokenId;
        private final Long userId;

        public TokenRevokedEvent(Long tokenId, Long userId, Instant occurredOn) {
            super(occurredOn);
            this.tokenId = tokenId;
            this.userId = userId;
        }
    }

    @Getter
    public static class TokenRefreshedEvent extends DomainEvent {
        private final Long userId;
        private final Long oldTokenId;
        private final Long newTokenId;

        public TokenRefreshedEvent(Long userId, Long oldTokenId, Long newTokenId, Instant occurredOn) {
            super(occurredOn);
            this.userId = userId;
            this.oldTokenId = oldTokenId;
            this.newTokenId = newTokenId;
        }
    }
}
