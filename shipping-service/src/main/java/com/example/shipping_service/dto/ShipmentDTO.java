package com.example.shipping_service.dto;

import java.time.Instant;

public class ShipmentDTO {

    private final Long id;
    private final String orderId;
    private final Long userId;
    private final String carrier;
    private final String trackingNumber;
    private final String status;
    private final String recipientName;
    private final String recipientPhone;
    private final String addressLine;
    private final String ward;
    private final String district;
    private final String city;
    private final String country;
    private final Instant estimatedDeliveryDate;
    private final Instant actualDeliveryDate;
    private final String notes;
    private final Instant createdAt;
    private final Instant updatedAt;
    private final Long version;

    private ShipmentDTO(Builder b) {
        this.id = b.id;
        this.orderId = b.orderId;
        this.userId = b.userId;
        this.carrier = b.carrier;
        this.trackingNumber = b.trackingNumber;
        this.status = b.status;
        this.recipientName = b.recipientName;
        this.recipientPhone = b.recipientPhone;
        this.addressLine = b.addressLine;
        this.ward = b.ward;
        this.district = b.district;
        this.city = b.city;
        this.country = b.country;
        this.estimatedDeliveryDate = b.estimatedDeliveryDate;
        this.actualDeliveryDate = b.actualDeliveryDate;
        this.notes = b.notes;
        this.createdAt = b.createdAt;
        this.updatedAt = b.updatedAt;
        this.version = b.version;
    }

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

    public static Builder builder() { return new Builder(); }

    public static final class Builder {
        private Long id;
        private String orderId;
        private Long userId;
        private String carrier;
        private String trackingNumber;
        private String status;
        private String recipientName;
        private String recipientPhone;
        private String addressLine;
        private String ward;
        private String district;
        private String city;
        private String country;
        private Instant estimatedDeliveryDate;
        private Instant actualDeliveryDate;
        private String notes;
        private Instant createdAt;
        private Instant updatedAt;
        private Long version;

        public Builder id(Long id) { this.id = id; return this; }
        public Builder orderId(String orderId) { this.orderId = orderId; return this; }
        public Builder userId(Long userId) { this.userId = userId; return this; }
        public Builder carrier(String carrier) { this.carrier = carrier; return this; }
        public Builder trackingNumber(String trackingNumber) { this.trackingNumber = trackingNumber; return this; }
        public Builder status(String status) { this.status = status; return this; }
        public Builder recipientName(String recipientName) { this.recipientName = recipientName; return this; }
        public Builder recipientPhone(String recipientPhone) { this.recipientPhone = recipientPhone; return this; }
        public Builder addressLine(String addressLine) { this.addressLine = addressLine; return this; }
        public Builder ward(String ward) { this.ward = ward; return this; }
        public Builder district(String district) { this.district = district; return this; }
        public Builder city(String city) { this.city = city; return this; }
        public Builder country(String country) { this.country = country; return this; }
        public Builder estimatedDeliveryDate(Instant estimatedDeliveryDate) { this.estimatedDeliveryDate = estimatedDeliveryDate; return this; }
        public Builder actualDeliveryDate(Instant actualDeliveryDate) { this.actualDeliveryDate = actualDeliveryDate; return this; }
        public Builder notes(String notes) { this.notes = notes; return this; }
        public Builder createdAt(Instant createdAt) { this.createdAt = createdAt; return this; }
        public Builder updatedAt(Instant updatedAt) { this.updatedAt = updatedAt; return this; }
        public Builder version(Long version) { this.version = version; return this; }
        public ShipmentDTO build() { return new ShipmentDTO(this); }
    }
}
