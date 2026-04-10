package com.example.catalog_service.application.command.product;

import com.example.catalog_service.application.command.CommandHandler;
import com.example.catalog_service.domain.event.ProductDeletedEvent;
import com.example.catalog_service.domain.model.product.Product;
import com.example.catalog_service.domain.model.product.valueobject.ProductId;
import com.example.catalog_service.domain.repository.ProductRepository;
import com.example.catalog_service.domain.service.DomainEventPublisher;
import com.example.catalog_service.exception.ProductNotFoundException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Component
@RequiredArgsConstructor
@Slf4j
public class DeleteProductHandler implements CommandHandler<DeleteProductCommand, Void> {

    private final ProductRepository productRepository;
    private final DomainEventPublisher eventPublisher;

    @Override
    @CacheEvict(value = {"products", "product-list"}, allEntries = true)
    @Transactional
    public Void handle(DeleteProductCommand cmd) {
        log.info("Soft-deleting product: {}", cmd.getProductId());

        ProductId productId = ProductId.of(cmd.getProductId());

        // Fetch with variants so we can collect variant IDs for the event
        Product product = productRepository.findById(productId)
            .orElseThrow(() -> new ProductNotFoundException(cmd.getProductId()));

        // Collect variant IDs before deletion for event payload
        List<Long> variantIds = product.getVariants().stream()
            .map(v -> v.getId().value())
            .toList();

        // Soft-delete: @SQLDelete on ProductJpaEntity rewrites the DELETE to
        // "UPDATE products SET status='DELETED', deleted_at=NOW() WHERE id=? AND version=?"
        // @SQLRestriction then filters deleted products out of all future queries.
        productRepository.delete(productId);

        // Publish event so downstream services (search index, order service, etc.) react
        eventPublisher.publish(ProductDeletedEvent.of(
            cmd.getProductId(),
            variantIds,
            cmd.getDeletedBy()
        ));

        return null;
    }
}
