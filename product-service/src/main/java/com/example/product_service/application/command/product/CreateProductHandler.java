package com.example.product_service.application.command.product;

import com.example.product_service.application.command.CommandHandler;
import com.example.product_service.domain.event.ProductCreatedEvent;
import com.example.product_service.domain.model.product.Product;
import com.example.product_service.domain.model.product.Variant;
import com.example.product_service.domain.model.product.VariantAttr;
import com.example.product_service.domain.model.product.valueobject.*;
import com.example.product_service.domain.repository.ProductRepository;
import com.example.product_service.domain.service.DomainEventPublisher;
import com.example.product_service.domain.service.ProductDomainService;
import com.example.product_service.infrastructure.client.CategoryServiceClient;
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
    private final CategoryServiceClient categoryClient;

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
        boolean exists = categoryClient.existsAndActive(categoryId, authToken);
        if (!exists) {
            log.warn("Category {} not found or inactive (may be service unavailable)", categoryId);
            // Graceful degradation: warn but don't block if category service is down
            // In strict mode, throw exception: throw new IllegalArgumentException("Category not found: " + categoryId);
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
