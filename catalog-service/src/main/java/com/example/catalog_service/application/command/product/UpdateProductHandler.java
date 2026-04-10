package com.example.catalog_service.application.command.product;

import com.example.catalog_service.application.command.CommandHandler;
import com.example.catalog_service.domain.event.ProductStatusChangedEvent;
import com.example.catalog_service.domain.event.ProductUpdatedEvent;
import com.example.catalog_service.domain.model.product.Product;
import com.example.catalog_service.domain.model.product.valueobject.ProductId;
import com.example.catalog_service.domain.model.product.valueobject.ProductStatus;
import com.example.catalog_service.domain.repository.ProductRepository;
import com.example.catalog_service.domain.service.DomainEventPublisher;
import com.example.catalog_service.exception.ProductNotFoundException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@RequiredArgsConstructor
@Slf4j
public class UpdateProductHandler implements CommandHandler<UpdateProductCommand, Void> {

    private final ProductRepository productRepository;
    private final DomainEventPublisher eventPublisher;

    @Override
    @CacheEvict(value = {"products", "product-list"}, allEntries = true)
    @Transactional
    public Void handle(UpdateProductCommand cmd) {
        log.info("Updating product: {}", cmd.getProductId());

        Product product = productRepository.findById(ProductId.of(cmd.getProductId()))
            .orElseThrow(() -> new ProductNotFoundException(cmd.getProductId()));

        // Capture old status before any mutations for change-detection
        ProductStatus oldStatus = product.getStatus();

        // Update basic info
        product.update(cmd.getName(), cmd.getDescription(), cmd.getCategoryId(), cmd.getBrand());

        // Update images
        product.updateImages(cmd.getThumbnail(), cmd.getImages());

        // Update status
        ProductStatus newStatus = oldStatus;
        if (cmd.getStatus() != null) {
            newStatus = ProductStatus.fromString(cmd.getStatus());
            switch (newStatus) {
                case ACTIVE -> {
                    // Guard: product must have at least one active variant before going ACTIVE
                    boolean hasActiveVariant = product.getVariants().stream()
                        .anyMatch(v -> v.getStatus() != null && v.getStatus().canSell());
                    if (!hasActiveVariant) {
                        throw new IllegalStateException(
                            "Cannot activate product " + cmd.getProductId() +
                            ": it has no active variants. Add or activate at least one variant first.");
                    }
                    product.activate();
                }
                case INACTIVE -> product.deactivate();
                case DRAFT -> product.draft();
                case DELETED -> throw new IllegalArgumentException(
                    "Use the delete endpoint to delete a product; cannot set status to DELETED directly.");
            }
        }

        // Save
        productRepository.save(product);

        // Always publish the general updated event
        eventPublisher.publish(ProductUpdatedEvent.of(
            product.getId().value(),
            product.getName(),
            cmd.getUpdatedBy()
        ));

        // Additionally publish a status-changed event when the status actually changed
        if (!oldStatus.equals(newStatus)) {
            log.info("Product {} status changed: {} -> {}", cmd.getProductId(), oldStatus, newStatus);
            eventPublisher.publish(ProductStatusChangedEvent.of(
                product.getId().value(),
                oldStatus.name(),
                newStatus.name(),
                cmd.getUpdatedBy()
            ));
        }

        return null;
    }
}
