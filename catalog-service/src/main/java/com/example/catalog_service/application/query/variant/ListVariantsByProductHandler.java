package com.example.catalog_service.application.query.variant;

import com.example.catalog_service.application.dto.VariantDTO;
import com.example.catalog_service.application.query.QueryHandler;
import com.example.catalog_service.domain.model.product.valueobject.ProductId;
import com.example.catalog_service.domain.repository.VariantRepository;
import com.example.catalog_service.infrastructure.persistence.mapper.VariantMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Component
@RequiredArgsConstructor
public class ListVariantsByProductHandler implements QueryHandler<ListVariantsByProductQuery, List<VariantDTO>> {

    private final VariantRepository variantRepository;
    private final VariantMapper variantMapper;

    @Override
    @Transactional(readOnly = true)
    public List<VariantDTO> handle(ListVariantsByProductQuery query) {
        return variantRepository.findByProductId(ProductId.of(query.getProductId())).stream()
            .map(variantMapper::toDTO)
            .toList();
    }
}
