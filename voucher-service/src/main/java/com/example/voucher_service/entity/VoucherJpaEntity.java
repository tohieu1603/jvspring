package com.example.voucher_service.entity;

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

import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(
    name = "vouchers",
    uniqueConstraints = @UniqueConstraint(columnNames = "code"),
    indexes = {
        @Index(name = "idx_voucher_active", columnList = "active"),
        @Index(name = "idx_voucher_end_date", columnList = "endDate")
    }
)
public class VoucherJpaEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true)
    private String code;

    // PERCENTAGE hoặc FIXED_AMOUNT
    @Column(nullable = false, length = 20)
    private String type;

    // Giá trị giảm: nếu PERCENTAGE thì 10 = 10%, nếu FIXED_AMOUNT thì 50000 = 50.000đ
    @Column(nullable = false)
    private BigDecimal discountValue;

    // Đơn hàng tối thiểu để áp dụng voucher
    private BigDecimal minOrderAmount;

    // Giảm giá tối đa (chỉ dùng khi type=PERCENTAGE, VD: giảm 20% nhưng tối đa 100.000đ)
    private BigDecimal maxDiscountAmount;

    // Số lần sử dụng tối đa (null = không giới hạn)
    private Integer usageLimit;

    // Số lần mỗi user được dùng (null = không giới hạn)
    @Column(name = "usage_limit_per_user")
    private Integer usageLimitPerUser;

    @Column(nullable = false)
    private int usedCount = 0;

    private Instant startDate;

    private Instant endDate;

    @Column(nullable = false)
    private boolean active = true;

    // ALL = tất cả user, NEW_USER = user mới, SPECIFIC = danh sách cụ thể
    @Column(name = "target_user_type", length = 20)
    private String targetUserType = "ALL";

    // Danh sách userId được áp dụng (khi targetUserType=SPECIFIC), lưu dạng CSV: "1,2,3"
    @Column(name = "target_user_ids", columnDefinition = "TEXT")
    private String targetUserIds;

    // Danh sách productId được áp dụng (null = tất cả sản phẩm), lưu CSV
    @Column(name = "applicable_product_ids", columnDefinition = "TEXT")
    private String applicableProductIds;

    // Danh sách categoryId được áp dụng (null = tất cả danh mục), lưu CSV
    @Column(name = "applicable_category_ids", columnDefinition = "TEXT")
    private String applicableCategoryIds;

    @Column(columnDefinition = "TEXT")
    private String description;

    @Column(nullable = false, updatable = false)
    private Instant createdAt;

    private Instant updatedAt;

    @Version
    private Long version;

    // Required by JPA
    public VoucherJpaEntity() {}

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

    public Integer getUsageLimitPerUser() { return usageLimitPerUser; }
    public String getTargetUserType() { return targetUserType; }
    public String getTargetUserIds() { return targetUserIds; }
    public String getApplicableProductIds() { return applicableProductIds; }
    public String getApplicableCategoryIds() { return applicableCategoryIds; }

    // Setters for mutable fields
    public void setUsageLimitPerUser(Integer v) { this.usageLimitPerUser = v; }
    public void setTargetUserType(String v) { this.targetUserType = v; }
    public void setTargetUserIds(String v) { this.targetUserIds = v; }
    public void setApplicableProductIds(String v) { this.applicableProductIds = v; }
    public void setApplicableCategoryIds(String v) { this.applicableCategoryIds = v; }
    public void setCode(String code) { this.code = code; }
    public void setType(String type) { this.type = type; }
    public void setDiscountValue(BigDecimal discountValue) { this.discountValue = discountValue; }
    public void setMinOrderAmount(BigDecimal minOrderAmount) { this.minOrderAmount = minOrderAmount; }
    public void setMaxDiscountAmount(BigDecimal maxDiscountAmount) { this.maxDiscountAmount = maxDiscountAmount; }
    public void setUsageLimit(Integer usageLimit) { this.usageLimit = usageLimit; }
    public void setUsedCount(int usedCount) { this.usedCount = usedCount; }
    public void setStartDate(Instant startDate) { this.startDate = startDate; }
    public void setEndDate(Instant endDate) { this.endDate = endDate; }
    public void setActive(boolean active) { this.active = active; }
    public void setDescription(String description) { this.description = description; }
}
