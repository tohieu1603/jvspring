package com.example.catalog_service.domain.service;

import com.example.catalog_service.domain.model.product.Product;
import com.example.catalog_service.domain.model.product.Variant;
import com.example.catalog_service.domain.model.product.valueobject.Slug;
import com.example.catalog_service.domain.repository.ProductRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/**
 * Domain service for Product aggregate business rules.
 */
@Service
@RequiredArgsConstructor
public class ProductDomainService {

    private final ProductRepository productRepository;

    /**
     * Validates product can be created with unique slug.
     */
    public void validateUniqueSlug(Slug slug) {
        if (productRepository.existsBySlug(slug)) {
            throw new IllegalArgumentException("Product with slug already exists: " + slug.value());
        }
    }

    /**
     * Validates product has at least one variant before activation.
     */
    public void validateCanActivate(Product product) {
        if (product.getVariants().isEmpty()) {
            throw new IllegalStateException("Product must have at least one variant to be activated");
        }
    }

    /**
     * Validates variant has valid pricing.
     */
    public void validateVariantPricing(Variant variant) {
        if (variant.getPrice() == null || variant.getPrice().amount() == null) {
            throw new IllegalArgumentException("Variant must have a price");
        }
        if (variant.getSalePrice() != null && variant.getSalePrice().isGreaterThan(variant.getPrice())) {
            throw new IllegalArgumentException("Sale price cannot be greater than regular price");
        }
    }

    /**
     * Calculates if product should be marked out of stock.
     */
    public boolean shouldMarkOutOfStock(Product product) {
        return product.getVariants().stream()
            .noneMatch(Variant::isAvailable);
    }
}
