package com.example.auth_service.infrastructure.persistence.jpa.entity;

import jakarta.persistence.*;
import lombok.*;

import java.time.Instant;

@Entity
@Table(name = "refresh_tokens", indexes = {
    // Tra cứu danh sách refresh token của 1 user (findByUserId, findValidTokensByUserId)
    @Index(name = "idx_rt_user_id", columnList = "user_id"),
    // Phát hiện / thu hồi token cùng family (rotation + reuse detection)
    @Index(name = "idx_rt_family", columnList = "family"),
    // Lọc nhanh các token còn hiệu lực (revoked=false AND expiry_date>now)
    @Index(name = "idx_rt_revoked_expiry", columnList = "revoked,expiry_date")
})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class RefreshTokenJpaEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(unique = true, nullable = false, length = 500)
    private String token;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    private UserJpaEntity user;

    @Column(name = "expiry_date", nullable = false)
    private Instant expiryDate;

    @Column(nullable = false)
    @Builder.Default
    private Boolean revoked = false;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "revoked_at")
    private Instant revokedAt;

    /** Token family UUID — all rotated tokens from same login share this */
    @Column(name = "family", nullable = false, length = 100)
    private String family;

    /** Rotation depth within family — root=0, increments on each refresh */
    @Column(name = "generation", nullable = false)
    @Builder.Default
    private Integer generation = 0;

    /** Why the token was revoked (NORMAL, REUSE_DETECTED, FAMILY_REVOKED, USER_INITIATED, EXPIRED) */
    @Column(name = "revoked_reason", length = 50)
    private String revokedReason;

    @PrePersist
    protected void onCreate() {
        createdAt = Instant.now();
    }
}
