package com.example.catalog_service.infrastructure.persistence.jpa.entity;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.SQLDelete;
import org.hibernate.annotations.SQLRestriction;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

/**
 * SPU (Standard Product Unit) - Main product info.
 * Each product can have multiple variants (SKUs).
 * Soft-delete is implemented via status='DELETED' and deleted_at timestamp.
 * The @SQLDelete annotation overrides the physical DELETE with a status update,
 * and @SQLRestriction filters out soft-deleted rows from all queries automatically.
 */
@Entity
@Table(name = "products", indexes = {
    @Index(name = "idx_prod_slug", columnList = "slug", unique = true),
    @Index(name = "idx_prod_cat", columnList = "cat_id"),
    @Index(name = "idx_prod_status", columnList = "status")
})
@SQLDelete(sql = "UPDATE products SET status = 'DELETED', deleted_at = NOW() WHERE id = ? AND version = ?")
@SQLRestriction("status <> 'DELETED'")
@Getter @Setter
@NoArgsConstructor @AllArgsConstructor
@Builder
public class ProductJpaEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 200)
    private String name;

    @Column(nullable = false, unique = true, length = 200)
    private String slug;

    @Column(length = 2000)
    private String desc;

    @Column(name = "cat_id")
    private Long catId;

    @Column(length = 100)
    private String brand;

    @Column(length = 500)
    private String thumb; // thumbnail image

    @Column(columnDefinition = "TEXT")
    private String images; // JSON array of image URLs

    // SEO fields
    @Column(name = "meta_title", length = 70)
    private String metaTitle;

    @Column(name = "meta_description", length = 160)
    private String metaDescription;

    @Column(name = "meta_keywords", length = 300)
    private String metaKeywords;

    @Column(nullable = false, length = 20)
    @Builder.Default
    private String status = "ACTIVE"; // ACTIVE, INACTIVE, DRAFT

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at")
    private Instant updatedAt;

    @Column(name = "created_by")
    private Long createdBy;

    /** Timestamp when this product was soft-deleted; null if not deleted. */
    @Column(name = "deleted_at")
    private Instant deletedAt;

    @Version
    private Long version;

    @OneToMany(mappedBy = "product", cascade = CascadeType.ALL, orphanRemoval = true)
    @Builder.Default
    private List<VariantJpaEntity> variants = new ArrayList<>();

    @PrePersist
    void onCreate() {
        createdAt = Instant.now();
        if (slug == null) slug = generateSlug(name);
    }

    @PreUpdate
    void onUpdate() {
        updatedAt = Instant.now();
    }

    public void addVariant(VariantJpaEntity v) {
        variants.add(v);
        v.setProduct(this);
    }

    public void removeVariant(VariantJpaEntity v) {
        variants.remove(v);
        v.setProduct(null);
    }

    private String generateSlug(String name) {
        return name.toLowerCase()
            .replaceAll("[^a-z0-9\\s-]", "")
            .replaceAll("\\s+", "-")
            .replaceAll("-+", "-")
            + "-" + System.currentTimeMillis();
    }
}
