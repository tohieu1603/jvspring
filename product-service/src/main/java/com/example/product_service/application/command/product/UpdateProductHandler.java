package com.example.product_service.application.command.product;

import com.example.product_service.application.command.CommandHandler;
import com.example.product_service.domain.event.ProductUpdatedEvent;
import com.example.product_service.domain.model.product.Product;
import com.example.product_service.domain.model.product.valueobject.ProductId;
import com.example.product_service.domain.model.product.valueobject.ProductStatus;
import com.example.product_service.domain.repository.ProductRepository;
import com.example.product_service.domain.service.DomainEventPublisher;
import com.example.product_service.exception.ProductNotFoundException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@RequiredArgsConstructor
@Slf4j
public class UpdateProductHandler implements CommandHandler<UpdateProductCommand, Void> {

    private final ProductRepository productRepository;
    private final DomainEventPublisher eventPublisher;

    @Override
    @Transactional
    public Void handle(UpdateProductCommand cmd) {
        log.info("Updating product: {}", cmd.getProductId());

        Product product = productRepository.findById(ProductId.of(cmd.getProductId()))
            .orElseThrow(() -> new ProductNotFoundException(cmd.getProductId()));

        // Update basic info
        product.update(cmd.getName(), cmd.getDescription(), cmd.getCategoryId(), cmd.getBrand());

        // Update images
        product.updateImages(cmd.getThumbnail(), cmd.getImages());

        // Update status
        if (cmd.getStatus() != null) {
            ProductStatus status = ProductStatus.fromString(cmd.getStatus());
            switch (status) {
                case ACTIVE -> product.activate();
                case INACTIVE -> product.deactivate();
                case DRAFT -> product.draft();
            }
        }

        // Save
        productRepository.save(product);

        // Publish event
        eventPublisher.publish(ProductUpdatedEvent.of(
            product.getId().value(),
            product.getName(),
            cmd.getUpdatedBy()
        ));

        return null;
    }
}
