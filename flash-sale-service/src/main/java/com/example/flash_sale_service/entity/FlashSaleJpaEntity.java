package com.example.flash_sale_service.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import jakarta.persistence.Version;

import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(
    name = "flash_sales",
    indexes = {
        @Index(name = "idx_flash_sale_status", columnList = "status"),
        @Index(name = "idx_flash_sale_start_time", columnList = "startTime"),
        @Index(name = "idx_flash_sale_product_id", columnList = "productId")
    }
)
public class FlashSaleJpaEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String productId;

    private String productName;

    @Column(nullable = false)
    private BigDecimal originalPrice;

    @Column(nullable = false)
    private BigDecimal salePrice;

    @Column(nullable = false)
    private int totalSlots;

    @Column(nullable = false)
    private int reservedSlots = 0;

    /** Maximum number of participations allowed per user (default 1). */
    @Column(nullable = false)
    private int maxPerUser = 1;

    @Column(nullable = false)
    private Instant startTime;

    @Column(nullable = false)
    private Instant endTime;

    private String status;

    @Column(columnDefinition = "TEXT")
    private String description;

    @Column(nullable = false, updatable = false)
    private Instant createdAt;

    private Instant updatedAt;

    @Version
    private Long version;

    public FlashSaleJpaEntity() {}

    @PrePersist
    void prePersist() {
        Instant now = Instant.now();
        this.createdAt = now;
        this.updatedAt = now;
    }

    @PreUpdate
    void preUpdate() {
        this.updatedAt = Instant.now();
    }

    // Getters
    public Long getId() { return id; }
    public String getProductId() { return productId; }
    public String getProductName() { return productName; }
    public BigDecimal getOriginalPrice() { return originalPrice; }
    public BigDecimal getSalePrice() { return salePrice; }
    public int getTotalSlots() { return totalSlots; }
    public int getReservedSlots() { return reservedSlots; }
    public int getMaxPerUser() { return maxPerUser; }
    public Instant getStartTime() { return startTime; }
    public Instant getEndTime() { return endTime; }
    public String getStatus() { return status; }
    public String getDescription() { return description; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
    public Long getVersion() { return version; }

    // Setters
    public void setProductId(String productId) { this.productId = productId; }
    public void setProductName(String productName) { this.productName = productName; }
    public void setOriginalPrice(BigDecimal originalPrice) { this.originalPrice = originalPrice; }
    public void setSalePrice(BigDecimal salePrice) { this.salePrice = salePrice; }
    public void setTotalSlots(int totalSlots) { this.totalSlots = totalSlots; }
    public void setReservedSlots(int reservedSlots) { this.reservedSlots = reservedSlots; }
    public void setMaxPerUser(int maxPerUser) { this.maxPerUser = maxPerUser; }
    public void setStartTime(Instant startTime) { this.startTime = startTime; }
    public void setEndTime(Instant endTime) { this.endTime = endTime; }
    public void setStatus(String status) { this.status = status; }
    public void setDescription(String description) { this.description = description; }
}
