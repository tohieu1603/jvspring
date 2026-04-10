package com.example.catalog_service.application.command.variant;

import com.example.catalog_service.application.command.CommandHandler;
import com.example.catalog_service.domain.model.product.Variant;
import com.example.catalog_service.domain.model.product.valueobject.*;
import com.example.catalog_service.domain.repository.VariantRepository;
import com.example.catalog_service.exception.VariantNotFoundException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@RequiredArgsConstructor
@Slf4j
public class UpdateVariantHandler implements CommandHandler<UpdateVariantCommand, Void> {

    private final VariantRepository variantRepository;

    @Override
    @Transactional
    public Void handle(UpdateVariantCommand cmd) {
        log.info("Updating variant: {}", cmd.getVariantId());

        // Use pessimistic write lock to prevent concurrent stock/price mutations
        // causing lost-update anomalies under high concurrency
        Variant variant = variantRepository.findByIdWithLock(VariantId.of(cmd.getVariantId()))
            .orElseThrow(() -> new VariantNotFoundException(cmd.getVariantId()));

        // Update pricing
        variant.updatePrice(
            cmd.getPrice() != null ? Money.of(cmd.getPrice()) : null,
            cmd.getCost() != null ? Money.of(cmd.getCost()) : null,
            cmd.getSalePrice() != null ? Money.of(cmd.getSalePrice()) : null
        );

        // Update quantity
        if (cmd.getQty() != null) {
            variant.updateQuantity(Quantity.of(cmd.getQty()));
        }

        // Update status
        if (cmd.getStatus() != null) {
            VariantStatus status = VariantStatus.fromString(cmd.getStatus());
            if (status == VariantStatus.ACTIVE) {
                variant.activate();
            } else if (status == VariantStatus.INACTIVE) {
                variant.deactivate();
            }
        }

        variantRepository.save(variant);
        return null;
    }
}
