package com.example.auth_service.infrastructure.persistence.jpa.entity;

import jakarta.persistence.*;
import lombok.*;

import java.time.Instant;

/**
 * JPA Entity for access-token blacklist entries.
 * Each row represents one revoked JWT (identified by its jti claim).
 * Rows are cleaned up once the token's natural expiry passes (via scheduled job).
 */
@Entity
@Table(name = "token_revocations", indexes = {
    @Index(name = "idx_token_revocations_token_id", columnList = "token_id"),
    @Index(name = "idx_token_revocations_expires_at", columnList = "expires_at")
})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class TokenRevocationJpaEntity {

    /** JWT jti claim — globally unique per token. */
    @Id
    @Column(name = "token_id", nullable = false, length = 36)
    private String tokenId;

    /** Owner of the revoked token (for bulk-revoke queries). */
    @Column(name = "user_id", nullable = false)
    private Long userId;

    /** Timestamp when revocation was recorded. */
    @Column(name = "revoked_at", nullable = false)
    private Instant revokedAt;

    /**
     * Original expiry of the JWT.
     * Used to set Redis TTL and to purge stale rows after tokens naturally expire.
     */
    @Column(name = "expires_at", nullable = false)
    private Instant expiresAt;

    /**
     * Human-readable reason for revocation.
     * Possible values: LOGOUT, ADMIN_REVOKE, SECURITY_BREACH, PASSWORD_CHANGE
     */
    @Column(name = "reason", nullable = false, length = 50)
    private String reason;
}
