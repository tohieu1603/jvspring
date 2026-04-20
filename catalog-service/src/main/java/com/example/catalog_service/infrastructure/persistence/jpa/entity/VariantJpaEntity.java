package com.example.catalog_service.infrastructure.persistence.jpa.entity;

import jakarta.persistence.*;
import lombok.*;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

/**
 * SKU (Stock Keeping Unit) - Product variant.
 * Each variant has unique combination of attributes (color, size, etc.)
 */
@Entity
@Table(name = "variants", indexes = {
    @Index(name = "idx_var_sku", columnList = "sku", unique = true),
    @Index(name = "idx_var_prod", columnList = "prod_id"),
    @Index(name = "idx_var_status", columnList = "status"),
    // Lọc hàng sắp hết (findLowStock): WHERE qty <= ? AND status = 'ACTIVE'
    @Index(name = "idx_var_qty_status", columnList = "qty,status")
})
@Getter @Setter
@NoArgsConstructor @AllArgsConstructor
@Builder
public class VariantJpaEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "prod_id", nullable = false)
    private ProductJpaEntity product;

    @Column(nullable = false, unique = true, length = 50)
    private String sku;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal price;

    @Column(precision = 12, scale = 2)
    private BigDecimal cost;

    @Column(precision = 12, scale = 2)
    private BigDecimal salePrice;

    @Column(nullable = false)
    @Builder.Default
    private Integer qty = 0; // stock quantity

    @Column(length = 500)
    private String img;

    @Column(precision = 8, scale = 2)
    private BigDecimal weight; // in grams

    @Column(nullable = false, length = 20)
    @Builder.Default
    private String status = "ACTIVE"; // ACTIVE, INACTIVE, OUT_OF_STOCK

    @Column(name = "sort_order")
    @Builder.Default
    private Integer sortOrder = 0;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    /** Timestamp when this variant was soft-deleted; null if not deleted. */
    @Column(name = "deleted_at")
    private Instant deletedAt;

    @Version
    private Long version;

    @OneToMany(mappedBy = "variant", cascade = CascadeType.ALL, orphanRemoval = true)
    @Builder.Default
    private List<VariantAttrJpaEntity> attrs = new ArrayList<>();

    @PrePersist
    void onCreate() {
        createdAt = Instant.now();
    }

    public void addAttr(VariantAttrJpaEntity attr) {
        attrs.add(attr);
        attr.setVariant(this);
    }

    public boolean isAvailable() {
        return "ACTIVE".equals(status) && qty > 0;
    }

    public boolean canReserve(int amount) {
        return qty >= amount;
    }
}
