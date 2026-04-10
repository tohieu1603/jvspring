package com.example.catalog_service.application.query.product;

import com.example.catalog_service.application.dto.ProductDTO;
import com.example.catalog_service.application.query.QueryHandler;
import com.example.catalog_service.domain.model.product.Product;
import com.example.catalog_service.domain.repository.ProductRepository;
import com.example.catalog_service.infrastructure.persistence.mapper.ProductMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@RequiredArgsConstructor
public class ListProductsHandler implements QueryHandler<ListProductsQuery, Page<ProductDTO>> {

    private final ProductRepository productRepository;
    private final ProductMapper productMapper;

    @Override
    @Transactional(readOnly = true)
    public Page<ProductDTO> handle(ListProductsQuery query) {
        Pageable pageable = PageRequest.of(query.getPage(), query.getSize());
        Page<Product> products;

        if (query.getSearch() != null && !query.getSearch().isBlank()) {
            products = productRepository.search(query.getSearch(), pageable);
        } else if (query.getCategoryId() != null) {
            products = productRepository.findByCategory(query.getCategoryId(), pageable);
        } else {
            products = productRepository.findAll(pageable);
        }

        return products.map(productMapper::toDTO);
    }
}
