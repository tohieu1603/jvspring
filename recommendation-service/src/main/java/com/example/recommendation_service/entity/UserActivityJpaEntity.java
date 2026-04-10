package com.example.recommendation_service.entity;

import jakarta.persistence.*;
import lombok.*;

import java.time.Instant;

/**
 * Persists user interaction events (views, purchases, cart adds, wishlist adds)
 * to build context for AI-powered recommendations.
 */
@Entity
@Table(name = "user_activities")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UserActivityJpaEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private Long userId;

    /**
     * Activity type: VIEW | PURCHASE | CART_ADD | WISHLIST
     */
    @Column(nullable = false, length = 20)
    private String activityType;

    @Column(nullable = false)
    private Long productId;

    @Column(nullable = false)
    private String productName;

    @Column
    private String categoryName;

    @Column(nullable = false, updatable = false)
    private Instant createdAt;

    @PrePersist
    protected void onCreate() {
        if (createdAt == null) {
            createdAt = Instant.now();
        }
    }
}
