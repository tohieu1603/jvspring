package com.example.product_service.application.query.variant;

import com.example.product_service.application.dto.VariantDTO;
import com.example.product_service.application.query.QueryHandler;
import com.example.product_service.domain.model.product.Variant;
import com.example.product_service.domain.model.product.valueobject.Sku;
import com.example.product_service.domain.model.product.valueobject.VariantId;
import com.example.product_service.domain.repository.VariantRepository;
import com.example.product_service.exception.VariantNotFoundException;
import com.example.product_service.infrastructure.persistence.mapper.VariantMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@RequiredArgsConstructor
public class GetVariantHandler implements QueryHandler<GetVariantQuery, VariantDTO> {

    private final VariantRepository variantRepository;
    private final VariantMapper variantMapper;

    @Override
    @Transactional(readOnly = true)
    public VariantDTO handle(GetVariantQuery query) {
        Variant variant;

        if (query.getVariantId() != null) {
            variant = variantRepository.findById(VariantId.of(query.getVariantId()))
                .orElseThrow(() -> new VariantNotFoundException(query.getVariantId()));
        } else if (query.getSku() != null) {
            variant = variantRepository.findBySku(Sku.of(query.getSku()))
                .orElseThrow(() -> new VariantNotFoundException("sku: " + query.getSku()));
        } else {
            throw new IllegalArgumentException("Either variantId or sku must be provided");
        }

        return variantMapper.toDTO(variant);
    }
}
