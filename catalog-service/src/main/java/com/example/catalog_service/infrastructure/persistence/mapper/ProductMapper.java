package com.example.catalog_service.infrastructure.persistence.mapper;

import com.example.catalog_service.application.dto.ProductDTO;
import com.example.catalog_service.application.dto.VariantDTO;
import com.example.catalog_service.domain.model.product.Product;
import com.example.catalog_service.domain.model.product.Variant;
import com.example.catalog_service.domain.model.product.VariantAttr;
import com.example.catalog_service.domain.model.product.valueobject.*;
import com.example.catalog_service.infrastructure.persistence.jpa.entity.*;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

@Component
@RequiredArgsConstructor
@Slf4j
public class ProductMapper {

    private final ObjectMapper objectMapper;
    private final VariantMapper variantMapper;

    // === JPA Entity -> Domain Entity ===
    public Product toDomain(ProductJpaEntity entity) {
        if (entity == null) return null;

        List<String> images = parseImages(entity.getImages());

        Product.ProductBuilder builder = Product.builder()
            .id(ProductId.of(entity.getId()))
            .name(entity.getName())
            .slug(Slug.of(entity.getSlug()))
            .description(entity.getDesc())
            .categoryId(entity.getCatId())
            .brand(entity.getBrand())
            .thumbnail(entity.getThumb())
            .images(images)
            .status(ProductStatus.fromString(entity.getStatus()))
            .metaTitle(entity.getMetaTitle())
            .metaDescription(entity.getMetaDescription())
            .metaKeywords(entity.getMetaKeywords())
            .createdAt(entity.getCreatedAt())
            .updatedAt(entity.getUpdatedAt())
            .createdBy(entity.getCreatedBy())
            .version(entity.getVersion());

        // Map variants (guard against uninitialized JPA collection)
        List<Variant> variants = entity.getVariants() == null ? List.of() :
            entity.getVariants().stream().map(variantMapper::toDomain).toList();

        return builder.variants(new ArrayList<>(variants)).build();
    }

    // === Domain Entity -> JPA Entity ===
    public ProductJpaEntity toJpaEntity(Product domain) {
        if (domain == null) return null;

        ProductJpaEntity entity = ProductJpaEntity.builder()
            .name(domain.getName())
            .slug(domain.getSlug().value())
            .desc(domain.getDescription())
            .catId(domain.getCategoryId())
            .brand(domain.getBrand())
            .thumb(domain.getThumbnail())
            .images(serializeImages(domain.getImages()))
            .status(domain.getStatus().name())
            .metaTitle(domain.getMetaTitle())
            .metaDescription(domain.getMetaDescription())
            .metaKeywords(domain.getMetaKeywords())
            .createdBy(domain.getCreatedBy())
            .version(domain.getVersion())
            .build();

        if (domain.getId() != null) {
            entity.setId(domain.getId().value());
        }

        // Map variants
        for (Variant v : domain.getVariants()) {
            VariantJpaEntity variantEntity = variantMapper.toJpaEntity(v);
            entity.addVariant(variantEntity);
        }

        return entity;
    }

    // === Domain Entity -> DTO ===
    public ProductDTO toDTO(Product domain) {
        if (domain == null) return null;

        Product.PriceRange priceRange = domain.getPriceRange();

        List<VariantDTO> variantDTOs = domain.getVariants().stream()
            .map(variantMapper::toDTO)
            .toList();

        return ProductDTO.builder()
            .id(domain.getId() != null ? domain.getId().value() : null)
            .name(domain.getName())
            .slug(domain.getSlug().value())
            .desc(domain.getDescription())
            .catId(domain.getCategoryId())
            .brand(domain.getBrand())
            .thumb(domain.getThumbnail())
            .images(domain.getImages())
            .status(domain.getStatus().name())
            .metaTitle(domain.getMetaTitle())
            .metaDescription(domain.getMetaDescription())
            .metaKeywords(domain.getMetaKeywords())
            .priceRange(new ProductDTO.PriceRange(priceRange.min(), priceRange.max()))
            .variantCount(domain.getVariants().size())
            .variants(variantDTOs)
            .build();
    }

    private List<String> parseImages(String json) {
        if (json == null || json.isBlank()) return new ArrayList<>();
        try {
            return objectMapper.readValue(json, new TypeReference<>() {});
        } catch (Exception e) {
            log.warn("Failed to parse images JSON", e);
            return new ArrayList<>();
        }
    }

    private String serializeImages(List<String> images) {
        if (images == null || images.isEmpty()) return null;
        try {
            return objectMapper.writeValueAsString(images);
        } catch (Exception e) {
            log.warn("Failed to serialize images", e);
            return null;
        }
    }
}
