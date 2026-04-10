package com.example.catalog_service.application.query.product;

import com.example.catalog_service.application.dto.ProductDTO;
import com.example.catalog_service.application.query.QueryHandler;
import com.example.catalog_service.domain.model.product.Product;
import com.example.catalog_service.domain.model.product.valueobject.ProductId;
import com.example.catalog_service.domain.model.product.valueobject.Slug;
import com.example.catalog_service.domain.repository.ProductRepository;
import com.example.catalog_service.exception.ProductNotFoundException;
import com.example.catalog_service.infrastructure.persistence.mapper.ProductMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@RequiredArgsConstructor
public class GetProductHandler implements QueryHandler<GetProductQuery, ProductDTO> {

    private final ProductRepository productRepository;
    private final ProductMapper productMapper;

    @Override
    @Transactional(readOnly = true)
    public ProductDTO handle(GetProductQuery query) {
        Product product;

        if (query.getProductId() != null) {
            product = productRepository.findById(ProductId.of(query.getProductId()))
                .orElseThrow(() -> new ProductNotFoundException(query.getProductId()));
        } else if (query.getSlug() != null) {
            product = productRepository.findBySlug(Slug.of(query.getSlug()))
                .orElseThrow(() -> new ProductNotFoundException(query.getSlug()));
        } else {
            throw new IllegalArgumentException("Either productId or slug must be provided");
        }

        return productMapper.toDTO(product);
    }
}
