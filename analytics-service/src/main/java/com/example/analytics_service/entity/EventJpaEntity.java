package com.example.analytics_service.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;

import java.time.Instant;

@Entity
@Table(
    name = "analytics_events",
    indexes = {
        @Index(name = "idx_event_type", columnList = "eventType"),
        @Index(name = "idx_event_created_at", columnList = "createdAt"),
        @Index(name = "idx_event_reference_id", columnList = "referenceId"),
        @Index(name = "idx_event_user_id", columnList = "userId")
    }
)
public class EventJpaEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String eventType;

    private Long userId;

    private String referenceId;

    private String referenceType;

    @Column(columnDefinition = "TEXT")
    private String metadata;

    private String ipAddress;

    @Column(nullable = false, updatable = false)
    private Instant createdAt;

    public EventJpaEntity() {}

    @PrePersist
    void prePersist() {
        this.createdAt = Instant.now();
    }

    public static EventJpaEntity create(String eventType, Long userId, String referenceId,
                                        String referenceType, String metadata, String ipAddress) {
        EventJpaEntity e = new EventJpaEntity();
        e.eventType = eventType;
        e.userId = userId;
        e.referenceId = referenceId;
        e.referenceType = referenceType;
        e.metadata = metadata;
        e.ipAddress = ipAddress;
        return e;
    }

    public Long getId() { return id; }
    public String getEventType() { return eventType; }
    public Long getUserId() { return userId; }
    public String getReferenceId() { return referenceId; }
    public String getReferenceType() { return referenceType; }
    public String getMetadata() { return metadata; }
    public String getIpAddress() { return ipAddress; }
    public Instant getCreatedAt() { return createdAt; }
}
