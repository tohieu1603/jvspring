package com.example.flash_sale_service.dto;

import java.math.BigDecimal;
import java.time.Instant;

public class FlashSaleDTO {

    private Long id;
    private String productId;
    private String productName;
    private BigDecimal originalPrice;
    private BigDecimal salePrice;
    private int totalSlots;
    private int reservedSlots;
    private int maxPerUser;
    private Instant startTime;
    private Instant endTime;
    private String status;
    private String description;
    private Instant createdAt;
    private Instant updatedAt;
    private Long version;

    private FlashSaleDTO() {}

    public static Builder builder() { return new Builder(); }

    public static class Builder {
        private final FlashSaleDTO obj = new FlashSaleDTO();

        public Builder id(Long id) { obj.id = id; return this; }
        public Builder productId(String productId) { obj.productId = productId; return this; }
        public Builder productName(String productName) { obj.productName = productName; return this; }
        public Builder originalPrice(BigDecimal originalPrice) { obj.originalPrice = originalPrice; return this; }
        public Builder salePrice(BigDecimal salePrice) { obj.salePrice = salePrice; return this; }
        public Builder totalSlots(int totalSlots) { obj.totalSlots = totalSlots; return this; }
        public Builder reservedSlots(int reservedSlots) { obj.reservedSlots = reservedSlots; return this; }
        public Builder maxPerUser(int maxPerUser) { obj.maxPerUser = maxPerUser; return this; }
        public Builder startTime(Instant startTime) { obj.startTime = startTime; return this; }
        public Builder endTime(Instant endTime) { obj.endTime = endTime; return this; }
        public Builder status(String status) { obj.status = status; return this; }
        public Builder description(String description) { obj.description = description; return this; }
        public Builder createdAt(Instant createdAt) { obj.createdAt = createdAt; return this; }
        public Builder updatedAt(Instant updatedAt) { obj.updatedAt = updatedAt; return this; }
        public Builder version(Long version) { obj.version = version; return this; }
        public FlashSaleDTO build() { return obj; }
    }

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
}
