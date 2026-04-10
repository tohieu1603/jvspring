package com.example.catalog_service.application.command.product;

import com.example.catalog_service.application.command.CommandHandler;
import com.example.catalog_service.domain.event.ProductCreatedEvent;
import com.example.catalog_service.domain.model.product.Product;
import com.example.catalog_service.domain.model.product.Variant;
import com.example.catalog_service.domain.model.product.VariantAttr;
import com.example.catalog_service.domain.model.product.valueobject.*;
import com.example.catalog_service.domain.model.category.valueobject.CategoryId;
import com.example.catalog_service.domain.repository.CategoryRepository;
import com.example.catalog_service.domain.repository.ProductRepository;
import com.example.catalog_service.domain.service.DomainEventPublisher;
import com.example.catalog_service.domain.service.ProductDomainService;
import com.example.catalog_service.infrastructure.ai.SeoGenerator;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@RequiredArgsConstructor
@Slf4j
public class CreateProductHandler implements CommandHandler<CreateProductCommand, Long> {

    private final ProductRepository productRepository;
    private final ProductDomainService productDomainService;
    private final DomainEventPublisher eventPublisher;
    private final CategoryRepository categoryRepository;
    private final SeoGenerator seoGenerator;

    @Override
    @Transactional
    public Long handle(CreateProductCommand cmd) {
        log.info("Creating product: {}", cmd.getName());

        // Validate category exists (if provided)
        if (cmd.getCategoryId() != null) {
            validateCategory(cmd.getCategoryId(), cmd.getAuthToken());
        }

        // Create product domain entity
        Product product = Product.create(
            cmd.getName(),
            cmd.getDescription(),
            cmd.getCategoryId(),
            cmd.getBrand(),
            cmd.getCreatedBy()
        );

        // Validate unique slug
        productDomainService.validateUniqueSlug(product.getSlug());

        // Update images
        product.updateImages(cmd.getThumbnail(), cmd.getImages());

        // Auto-generate SEO (AI or fallback)
        SeoGenerator.SeoContent seo = seoGenerator.generate(
                cmd.getName(), cmd.getDescription(), cmd.getBrand(), null);
        product.updateSeo(seo.metaTitle, seo.metaDescription, seo.metaKeywords);

        // Add variants
        if (cmd.getVariants() != null) {
            for (var varCmd : cmd.getVariants()) {
                Variant variant = buildVariant(varCmd);
                productDomainService.validateVariantPricing(variant);
                product.addVariant(variant);
            }
        }

        // Save product
        Product saved = productRepository.save(product);

        // Publish domain event
        eventPublisher.publish(ProductCreatedEvent.of(
            saved.getId().value(),
            saved.getName(),
            saved.getSlug().value(),
            saved.getCategoryId(),
            saved.getCreatedBy()
        ));

        return saved.getId().value();
    }

    private void validateCategory(Long categoryId, String authToken) {
        boolean active = categoryRepository.findById(CategoryId.of(categoryId))
            .map(c -> c.isActive())
            .orElse(false);
        if (!active) {
            throw new IllegalArgumentException("Category not found or inactive: " + categoryId);
        }
    }

    private Variant buildVariant(CreateProductCommand.VariantCmd cmd) {
        Variant.VariantBuilder builder = Variant.builder()
            .sku(Sku.of(cmd.getSku()))
            .price(Money.of(cmd.getPrice()))
            .cost(Money.of(cmd.getCost()))
            .salePrice(Money.of(cmd.getSalePrice()))
            .quantity(Quantity.of(cmd.getQty() != null ? cmd.getQty() : 0))
            .image(cmd.getImg())
            .weight(cmd.getWeight())
            .status(VariantStatus.ACTIVE);

        Variant variant = builder.build();

        if (cmd.getAttrs() != null) {
            for (var attrCmd : cmd.getAttrs()) {
                variant.addAttr(VariantAttr.builder()
                    .attrId(attrCmd.getAttrId())
                    .valId(attrCmd.getValId())
                    .valText(attrCmd.getValText())
                    .build());
            }
        }

        return variant;
    }
}
