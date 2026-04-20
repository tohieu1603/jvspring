package com.example.notification_service.entity;

import java.time.Instant;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "notifications", indexes = {
    // Lấy notification của 1 user (findByUserId)
    @Index(name = "idx_notif_user", columnList = "userId"),
    // Lọc chưa đọc / đã đọc theo user (findByUserIdAndIsRead)
    @Index(name = "idx_notif_user_read", columnList = "userId,is_read"),
    // Lọc theo loại thông báo cho user (findByUserIdAndType)
    @Index(name = "idx_notif_user_type", columnList = "userId,type")
})
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class NotificationJpaEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private Long userId;

    // NotificationType enum value: EMAIL, SMS, IN_APP, PUSH
    @Column(nullable = false)
    private String type;

    // Email address, phone number, device token — nullable for IN_APP
    private String channel;

    @Column(nullable = false)
    private String title;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String content;

    // NotificationStatus enum value: PENDING, SENT, FAILED, READ
    @Column(nullable = false)
    private String status;

    @Builder.Default
    private boolean isRead = false;

    // Populated when status = FAILED
    private String errorMessage;

    // ORDER, PAYMENT, SYSTEM, etc.
    private String referenceType;

    private String referenceId;

    @Column(nullable = false, updatable = false)
    private Instant createdAt;

    private Instant updatedAt;

    private Instant sentAt;

    private Instant readAt;

    @PrePersist
    protected void onCreate() {
        Instant now = Instant.now();
        createdAt = now;
        updatedAt = now;
    }

    @PreUpdate
    protected void onUpdate() {
        updatedAt = Instant.now();
    }
}
