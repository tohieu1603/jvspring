package com.example.voucher_service.dto;

import java.math.BigDecimal;
import java.time.Instant;

public class VoucherDTO {

    private final Long id;
    private final String code;
    private final String type;
    private final BigDecimal discountValue;
    private final BigDecimal minOrderAmount;
    private final BigDecimal maxDiscountAmount;
    private final Integer usageLimit;
    private final int usedCount;
    private final Instant startDate;
    private final Instant endDate;
    private final boolean active;
    private final String description;
    private final Instant createdAt;
    private final Instant updatedAt;
    private final Long version;

    private VoucherDTO(Builder b) {
        this.id = b.id;
        this.code = b.code;
        this.type = b.type;
        this.discountValue = b.discountValue;
        this.minOrderAmount = b.minOrderAmount;
        this.maxDiscountAmount = b.maxDiscountAmount;
        this.usageLimit = b.usageLimit;
        this.usedCount = b.usedCount;
        this.startDate = b.startDate;
        this.endDate = b.endDate;
        this.active = b.active;
        this.description = b.description;
        this.createdAt = b.createdAt;
        this.updatedAt = b.updatedAt;
        this.version = b.version;
    }

    public Long getId() { return id; }
    public String getCode() { return code; }
    public String getType() { return type; }
    public BigDecimal getDiscountValue() { return discountValue; }
    public BigDecimal getMinOrderAmount() { return minOrderAmount; }
    public BigDecimal getMaxDiscountAmount() { return maxDiscountAmount; }
    public Integer getUsageLimit() { return usageLimit; }
    public int getUsedCount() { return usedCount; }
    public Instant getStartDate() { return startDate; }
    public Instant getEndDate() { return endDate; }
    public boolean isActive() { return active; }
    public String getDescription() { return description; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
    public Long getVersion() { return version; }

    public static Builder builder() { return new Builder(); }

    public static final class Builder {
        private Long id;
        private String code;
        private String type;
        private BigDecimal discountValue;
        private BigDecimal minOrderAmount;
        private BigDecimal maxDiscountAmount;
        private Integer usageLimit;
        private int usedCount;
        private Instant startDate;
        private Instant endDate;
        private boolean active;
        private String description;
        private Instant createdAt;
        private Instant updatedAt;
        private Long version;

        public Builder id(Long id) { this.id = id; return this; }
        public Builder code(String code) { this.code = code; return this; }
        public Builder type(String type) { this.type = type; return this; }
        public Builder discountValue(BigDecimal discountValue) { this.discountValue = discountValue; return this; }
        public Builder minOrderAmount(BigDecimal minOrderAmount) { this.minOrderAmount = minOrderAmount; return this; }
        public Builder maxDiscountAmount(BigDecimal maxDiscountAmount) { this.maxDiscountAmount = maxDiscountAmount; return this; }
        public Builder usageLimit(Integer usageLimit) { this.usageLimit = usageLimit; return this; }
        public Builder usedCount(int usedCount) { this.usedCount = usedCount; return this; }
        public Builder startDate(Instant startDate) { this.startDate = startDate; return this; }
        public Builder endDate(Instant endDate) { this.endDate = endDate; return this; }
        public Builder active(boolean active) { this.active = active; return this; }
        public Builder description(String description) { this.description = description; return this; }
        public Builder createdAt(Instant createdAt) { this.createdAt = createdAt; return this; }
        public Builder updatedAt(Instant updatedAt) { this.updatedAt = updatedAt; return this; }
        public Builder version(Long version) { this.version = version; return this; }
        public VoucherDTO build() { return new VoucherDTO(this); }
    }
}
