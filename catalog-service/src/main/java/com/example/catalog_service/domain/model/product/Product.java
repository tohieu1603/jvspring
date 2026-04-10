package com.example.catalog_service.domain.model.product;

import com.example.catalog_service.domain.model.product.valueobject.*;
import lombok.Builder;
import lombok.Getter;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Product (SPU) - Aggregate Root.
 * Encapsulates all product business logic.
 */
@Getter
@Builder
public class Product {
    private ProductId id;
    private String name;
    private Slug slug;
    private String description;
    private Long categoryId;
    private String brand;
    private String thumbnail;
    private List<String> images;
    private ProductStatus status;
    // SEO
    private String metaTitle;
    private String metaDescription;
    private String metaKeywords;
    private Instant createdAt;
    private Instant updatedAt;
    private Long createdBy;
    private Long version;

    @Builder.Default
    private List<Variant> variants = new ArrayList<>();

    // === Factory Methods ===
    public static Product create(String name, String desc, Long catId, String brand, Long createdBy) {
        return Product.builder()
            .name(name)
            .slug(Slug.generate(name))
            .description(desc)
            .categoryId(catId)
            .brand(brand)
            .status(ProductStatus.ACTIVE)
            .createdAt(Instant.now())
            .createdBy(createdBy)
            .images(new ArrayList<>())
            .variants(new ArrayList<>())
            .build();
    }

    // === Business Methods ===
    public void update(String name, String desc, Long catId, String brand) {
        if (name != null) this.name = name;
        if (desc != null) this.description = desc;
        if (catId != null) this.categoryId = catId;
        if (brand != null) this.brand = brand;
        this.updatedAt = Instant.now();
    }

    public void updateImages(String thumb, List<String> images) {
        if (thumb != null) this.thumbnail = thumb;
        if (images != null) this.images = new ArrayList<>(images);
    }

    public void updateSeo(String metaTitle, String metaDescription, String metaKeywords) {
        if (metaTitle != null) this.metaTitle = metaTitle;
        if (metaDescription != null) this.metaDescription = metaDescription;
        if (metaKeywords != null) this.metaKeywords = metaKeywords;
    }

    public void activate() {
        this.status = ProductStatus.ACTIVE;
        this.updatedAt = Instant.now();
    }

    public void deactivate() {
        this.status = ProductStatus.INACTIVE;
        this.updatedAt = Instant.now();
    }

    public void draft() {
        this.status = ProductStatus.DRAFT;
        this.updatedAt = Instant.now();
    }

    public void addVariant(Variant variant) {
        this.variants.add(variant);
    }

    public void removeVariant(VariantId variantId) {
        this.variants.removeIf(v -> variantId.equals(v.getId()));
    }

    public List<Variant> getVariants() {
        return Collections.unmodifiableList(variants);
    }

    // === Query Methods ===
    public PriceRange getPriceRange() {
        if (variants.isEmpty()) {
            return new PriceRange(BigDecimal.ZERO, BigDecimal.ZERO);
        }
        BigDecimal min = variants.stream()
            .map(Variant::getEffectivePrice)
            .filter(p -> p != null)
            .map(Money::amount)
            .min(BigDecimal::compareTo)
            .orElse(BigDecimal.ZERO);
        BigDecimal max = variants.stream()
            .map(Variant::getEffectivePrice)
            .filter(p -> p != null)
            .map(Money::amount)
            .max(BigDecimal::compareTo)
            .orElse(BigDecimal.ZERO);
        return new PriceRange(min, max);
    }

    public int getTotalStock() {
        return variants.stream()
            .mapToInt(v -> v.getQuantity().value())
            .sum();
    }

    public boolean hasAvailableVariants() {
        return variants.stream().anyMatch(Variant::isAvailable);
    }

    public boolean isActive() {
        return status.isActive();
    }

    // === Inner Classes ===
    public record PriceRange(BigDecimal min, BigDecimal max) {
        public boolean isSinglePrice() {
            return min.compareTo(max) == 0;
        }
    }
}
