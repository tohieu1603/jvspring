package com.example.auth_service.domain.model.token;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import com.example.auth_service.domain.event.DomainEvent;
import com.example.auth_service.domain.model.token.valueobject.GenerationNumber;
import com.example.auth_service.domain.model.token.valueobject.RevokedReason;
import com.example.auth_service.domain.model.token.valueobject.TokenExpiry;
import com.example.auth_service.domain.model.token.valueobject.TokenFamily;
import com.example.auth_service.domain.model.token.valueobject.TokenId;
import com.example.auth_service.domain.model.token.valueobject.TokenValue;
import com.example.auth_service.domain.model.user.valueobject.UserId;

import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.ToString;

/**
 * RefreshToken Aggregate Root
 * Manages refresh token lifecycle with token rotation, family tracking,
 * and reuse detection for security.
 */
@Getter
@EqualsAndHashCode(onlyExplicitlyIncluded = true)
@ToString(of = {"id", "userId", "family", "generation", "expiry", "revoked"})
public class RefreshToken {

    @EqualsAndHashCode.Include
    private TokenId id;
    private TokenValue tokenValue;
    private UserId userId;
    private TokenExpiry expiry;
    private boolean revoked;
    private Instant createdAt;
    private Instant revokedAt;

    // Token rotation fields
    private TokenFamily family;
    private GenerationNumber generation;
    private RevokedReason revokedReason;

    // Domain events
    private final List<DomainEvent> domainEvents = new ArrayList<>();

    private RefreshToken() {
        this.revoked = false;
    }

    /**
     * Factory: Create new refresh token (first token after login — generation 0, new family)
     */
    public static RefreshToken create(UserId userId, int expiryDays) {
        RefreshToken token = new RefreshToken();
        token.tokenValue = TokenValue.generate();
        token.userId = userId;
        token.expiry = TokenExpiry.fromDaysFromNow(expiryDays);
        token.family = TokenFamily.generate();
        token.generation = GenerationNumber.root();
        token.revoked = false;
        token.createdAt = Instant.now();

        token.addDomainEvent(new TokenCreatedEvent(
            userId.getValue(),
            token.family.getValue(),
            0,
            token.expiry.getExpiryDate(),
            token.createdAt
        ));

        return token;
    }

    /**
     * Factory: Rotate — create next-generation token in the same family
     */
    public static RefreshToken rotate(RefreshToken oldToken, int expiryDays) {
        RefreshToken token = new RefreshToken();
        token.tokenValue = TokenValue.generate();
        token.userId = oldToken.userId;
        token.expiry = TokenExpiry.fromDaysFromNow(expiryDays);
        token.family = oldToken.family;
        token.generation = oldToken.generation.next();
        token.revoked = false;
        token.createdAt = Instant.now();

        token.addDomainEvent(new TokenRefreshedEvent(
            oldToken.userId.getValue(),
            oldToken.id != null ? oldToken.id.getValue() : null,
            null,
            oldToken.family.getValue(),
            token.generation.getValue(),
            token.createdAt
        ));

        return token;
    }

    /**
     * Factory: Reconstitute from persistence
     */
    public static RefreshToken reconstitute(
        TokenId id,
        TokenValue tokenValue,
        UserId userId,
        TokenExpiry expiry,
        boolean revoked,
        Instant createdAt,
        Instant revokedAt,
        TokenFamily family,
        GenerationNumber generation,
        RevokedReason revokedReason
    ) {
        RefreshToken token = new RefreshToken();
        token.id = id;
        token.tokenValue = tokenValue;
        token.userId = userId;
        token.expiry = expiry;
        token.revoked = revoked;
        token.createdAt = createdAt;
        token.revokedAt = revokedAt;
        token.family = family;
        token.generation = generation;
        token.revokedReason = revokedReason;
        return token;
    }

    // ── Business Logic ──

    /**
     * Verify token validity — throws if revoked or expired
     */
    public void verifyValidity() {
        if (revoked) {
            throw new TokenRevokedException("Token has been revoked"
                + (revokedReason != null ? " (reason: " + revokedReason.getValue() + ")" : ""));
        }
        if (expiry.isExpired()) {
            throw new TokenExpiredException("Token expired at " + expiry.getExpiryDate());
        }
    }

    /**
     * Check if token is valid (no exception)
     */
    public boolean isValid() {
        return !revoked && expiry.isValid();
    }

    /**
     * Revoke token with a reason
     */
    public void revoke(RevokedReason reason) {
        if (revoked) {
            return;
        }
        this.revoked = true;
        this.revokedAt = Instant.now();
        this.revokedReason = reason;

        this.addDomainEvent(new TokenRevokedEvent(
            this.id != null ? this.id.getValue() : null,
            this.userId.getValue(),
            reason.getValue(),
            this.family != null ? this.family.getValue() : null,
            this.revokedAt
        ));
    }

    /**
     * Revoke token with default reason (NORMAL — used during standard rotation)
     */
    public void revoke() {
        revoke(RevokedReason.NORMAL);
    }

    /**
     * Check if this is a reuse attempt — token was already revoked
     * but someone is trying to use it again
     */
    public boolean isReuseAttempt() {
        return revoked;
    }

    /**
     * Check if token belongs to user
     */
    public boolean belongsTo(UserId userId) {
        return this.userId.equals(userId);
    }

    /**
     * Check if token will expire soon
     */
    public boolean willExpireSoon(long seconds) {
        return expiry.willExpireWithin(seconds);
    }

    /**
     * Get remaining validity time in seconds
     */
    public long getRemainingSeconds() {
        if (!isValid()) {
            return 0;
        }
        return expiry.getRemainingSeconds();
    }
    /**
     * Check if revocation was security-related (reuse or family revocation)
     */
    public boolean wasRevokedForSecurity() {
        return revokedReason != null && revokedReason.isSecurityRelated();
    }

    // Public setter for ID (used by infrastructure layer after persist)
    public void setId(TokenId id) {
        if (this.id != null) {
            throw new IllegalStateException("Token ID is already set");
        }
        this.id = id;
    }

    // ── Domain Events Management ──

    private void addDomainEvent(DomainEvent event) {
        this.domainEvents.add(event);
    }

    public List<DomainEvent> getDomainEvents() {
        return Collections.unmodifiableList(domainEvents);
    }

    public void clearDomainEvents() {
        this.domainEvents.clear();
    }

    // ── Custom Exceptions ──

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

    // ── Domain Events ──

    @Getter
    public static class TokenCreatedEvent extends DomainEvent {
        private final Long userId;
        private final String family;
        private final int generation;
        private final Instant expiryDate;

        public TokenCreatedEvent(Long userId, String family, int generation,
                                 Instant expiryDate, Instant occurredOn) {
            super(occurredOn);
            this.userId = userId;
            this.family = family;
            this.generation = generation;
            this.expiryDate = expiryDate;
        }
    }

    @Getter
    public static class TokenRevokedEvent extends DomainEvent {
        private final Long tokenId;
        private final Long userId;
        private final String reason;
        private final String family;

        public TokenRevokedEvent(Long tokenId, Long userId, String reason,
                                 String family, Instant occurredOn) {
            super(occurredOn);
            this.tokenId = tokenId;
            this.userId = userId;
            this.reason = reason;
            this.family = family;
        }
    }

    @Getter
    public static class TokenRefreshedEvent extends DomainEvent {
        private final Long userId;
        private final Long oldTokenId;
        private final Long newTokenId;
        private final String family;
        private final int newGeneration;

        public TokenRefreshedEvent(Long userId, Long oldTokenId, Long newTokenId,
                                   String family, int newGeneration, Instant occurredOn) {
            super(occurredOn);
            this.userId = userId;
            this.oldTokenId = oldTokenId;
            this.newTokenId = newTokenId;
            this.family = family;
            this.newGeneration = newGeneration;
        }
    }
}
