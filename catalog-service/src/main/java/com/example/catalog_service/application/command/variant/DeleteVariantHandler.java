package com.example.catalog_service.application.command.variant;

import com.example.catalog_service.application.command.CommandHandler;
import com.example.catalog_service.domain.event.VariantDeletedEvent;
import com.example.catalog_service.domain.model.product.Variant;
import com.example.catalog_service.domain.model.product.valueobject.VariantId;
import com.example.catalog_service.domain.repository.VariantRepository;
import com.example.catalog_service.domain.service.DomainEventPublisher;
import com.example.catalog_service.exception.VariantNotFoundException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@RequiredArgsConstructor
@Slf4j
public class DeleteVariantHandler implements CommandHandler<DeleteVariantCommand, Void> {

    private final VariantRepository variantRepository;
    private final DomainEventPublisher eventPublisher;

    @Override
    @Transactional
    public Void handle(DeleteVariantCommand cmd) {
        log.info("Soft-deleting variant: {}", cmd.getVariantId());

        VariantId variantId = VariantId.of(cmd.getVariantId());

        // Fetch first to get productId and SKU for the event payload
        Variant variant = variantRepository.findById(variantId)
            .orElseThrow(() -> new VariantNotFoundException(cmd.getVariantId()));

        // Soft-delete: sets status=INACTIVE and records deleted_at timestamp
        variantRepository.softDelete(variantId);

        // Publish event so product aggregate and search index can react
        eventPublisher.publish(VariantDeletedEvent.of(
            variant.getId().value(),
            variant.getProductId() != null ? variant.getProductId().value() : null,
            variant.getSku().value(),
            cmd.getDeletedBy()
        ));

        return null;
    }
}
