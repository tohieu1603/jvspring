package com.example.product_service.application.query.product;

import com.example.product_service.application.dto.ProductDTO;
import com.example.product_service.application.query.QueryHandler;
import com.example.product_service.domain.model.product.valueobject.ProductId;
import com.example.product_service.domain.repository.ProductRepository;
import com.example.product_service.infrastructure.persistence.mapper.ProductMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Component
@RequiredArgsConstructor
public class GetProductsByIdsHandler implements QueryHandler<GetProductsByIdsQuery, List<ProductDTO>> {

    private final ProductRepository productRepository;
    private final ProductMapper productMapper;

    @Override
    @Transactional(readOnly = true)
    public List<ProductDTO> handle(GetProductsByIdsQuery query) {
        List<ProductId> productIds = query.getProductIds().stream()
            .map(ProductId::of)
            .toList();

        return productRepository.findByIds(productIds).stream()
            .map(productMapper::toDTO)
            .toList();
    }
}
