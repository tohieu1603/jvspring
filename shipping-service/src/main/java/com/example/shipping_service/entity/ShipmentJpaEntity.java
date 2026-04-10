package com.example.shipping_service.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import jakarta.persistence.Version;

import java.time.Instant;

@Entity
@Table(
    name = "shipments",
    uniqueConstraints = @UniqueConstraint(columnNames = "orderId"),
    indexes = {
        @Index(name = "idx_shipment_user_id", columnList = "userId"),
        @Index(name = "idx_shipment_status", columnList = "status"),
        @Index(name = "idx_shipment_tracking", columnList = "trackingNumber"),
        @Index(name = "idx_shipment_order_id", columnList = "orderId")
    }
)
public class ShipmentJpaEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true)
    private String orderId;

    @Column(nullable = false)
    private Long userId;

    private String carrier;

    @Column(unique = true)
    private String trackingNumber;

    @Column(nullable = false)
    private String status;

    @Column(nullable = false)
    private String recipientName;

    @Column(nullable = false)
    private String recipientPhone;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String addressLine;

    private String ward;

    private String district;

    @Column(nullable = false)
    private String city;

    private String country = "Vietnam";

    private Instant estimatedDeliveryDate;

    private Instant actualDeliveryDate;

    @Column(columnDefinition = "TEXT")
    private String notes;

    @Column(nullable = false, updatable = false)
    private Instant createdAt;

    private Instant updatedAt;

    @Version
    private Long version;

    // Required by JPA
    public ShipmentJpaEntity() {}

    @PrePersist
    void prePersist() {
        Instant now = Instant.now();
        this.createdAt = now;
        this.updatedAt = now;
        if (this.country == null) {
            this.country = "Vietnam";
        }
    }

    @PreUpdate
    void preUpdate() {
        this.updatedAt = Instant.now();
    }

    // Static factory
    public static ShipmentJpaEntity create(String orderId, Long userId, String status,
                                           String recipientName, String recipientPhone,
                                           String addressLine, String city) {
        ShipmentJpaEntity e = new ShipmentJpaEntity();
        e.orderId = orderId;
        e.userId = userId;
        e.status = status;
        e.recipientName = recipientName;
        e.recipientPhone = recipientPhone;
        e.addressLine = addressLine;
        e.city = city;
        e.country = "Vietnam";
        return e;
    }

    // Getters
    public Long getId() { return id; }
    public String getOrderId() { return orderId; }
    public Long getUserId() { return userId; }
    public String getCarrier() { return carrier; }
    public String getTrackingNumber() { return trackingNumber; }
    public String getStatus() { return status; }
    public String getRecipientName() { return recipientName; }
    public String getRecipientPhone() { return recipientPhone; }
    public String getAddressLine() { return addressLine; }
    public String getWard() { return ward; }
    public String getDistrict() { return district; }
    public String getCity() { return city; }
    public String getCountry() { return country; }
    public Instant getEstimatedDeliveryDate() { return estimatedDeliveryDate; }
    public Instant getActualDeliveryDate() { return actualDeliveryDate; }
    public String getNotes() { return notes; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
    public Long getVersion() { return version; }

    // Setters for mutable state fields
    public void setCarrier(String carrier) { this.carrier = carrier; }
    public void setTrackingNumber(String trackingNumber) { this.trackingNumber = trackingNumber; }
    public void setStatus(String status) { this.status = status; }
    public void setWard(String ward) { this.ward = ward; }
    public void setDistrict(String district) { this.district = district; }
    public void setEstimatedDeliveryDate(Instant estimatedDeliveryDate) { this.estimatedDeliveryDate = estimatedDeliveryDate; }
    public void setActualDeliveryDate(Instant actualDeliveryDate) { this.actualDeliveryDate = actualDeliveryDate; }
    public void setNotes(String notes) { this.notes = notes; }
}
