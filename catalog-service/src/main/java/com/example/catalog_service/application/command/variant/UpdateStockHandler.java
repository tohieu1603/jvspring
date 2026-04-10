package com.example.catalog_service.application.command.variant;

import com.example.catalog_service.application.command.CommandHandler;
import com.example.catalog_service.domain.event.StockUpdatedEvent;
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
public class UpdateStockHandler implements CommandHandler<UpdateStockCommand, Integer> {

    private final VariantRepository variantRepository;
    private final DomainEventPublisher eventPublisher;

    @Override
    @Transactional
    public Integer handle(UpdateStockCommand cmd) {
        log.info("Updating stock for variant {}: delta={}", cmd.getVariantId(), cmd.getDelta());

        // Get variant with lock
        Variant variant = variantRepository.findByIdWithLock(VariantId.of(cmd.getVariantId()))
            .orElseThrow(() -> new VariantNotFoundException(cmd.getVariantId()));

        int oldQty = variant.getQuantity().value();

        // Adjust stock
        variant.adjustStock(cmd.getDelta());

        // Save
        Variant saved = variantRepository.save(variant);
        int newQty = saved.getQuantity().value();

        // Publish event
        eventPublisher.publish(StockUpdatedEvent.of(
            saved.getId().value(),
            saved.getSku().value(),
            oldQty,
            newQty
        ));

        return newQty;
    }
}
