package com.example.product_service.application.command.variant;

import com.example.product_service.application.command.CommandHandler;
import com.example.product_service.domain.model.product.valueobject.VariantId;
import com.example.product_service.domain.repository.VariantRepository;
import com.example.product_service.exception.VariantNotFoundException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@RequiredArgsConstructor
@Slf4j
public class DeleteVariantHandler implements CommandHandler<DeleteVariantCommand, Void> {

    private final VariantRepository variantRepository;

    @Override
    @Transactional
    public Void handle(DeleteVariantCommand cmd) {
        log.info("Deleting variant: {}", cmd.getVariantId());

        VariantId variantId = VariantId.of(cmd.getVariantId());

        if (!variantRepository.existsById(variantId)) {
            throw new VariantNotFoundException(cmd.getVariantId());
        }

        variantRepository.delete(variantId);
        return null;
    }
}
