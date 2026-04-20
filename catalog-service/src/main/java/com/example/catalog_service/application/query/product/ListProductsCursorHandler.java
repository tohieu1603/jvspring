package com.example.catalog_service.application.query.product;

import com.example.catalog_service.application.dto.ProductDTO;
import com.example.catalog_service.domain.model.product.Product;
import com.example.catalog_service.domain.repository.ProductRepository;
import com.example.catalog_service.infrastructure.persistence.mapper.ProductMapper;
import com.microservices.common.dto.CursorPage;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * Cursor-based handler cho list products ACTIVE.
 * Hiệu năng tốt hơn offset khi data lớn (>100k products) + UX infinite scroll.
 */
@Component
@RequiredArgsConstructor
public class ListProductsCursorHandler {

    private static final int MIN_SIZE = 1;
    private static final int MAX_SIZE = 100;
    private static final int DEFAULT_SIZE = 20;

    private final ProductRepository productRepository;
    private final ProductMapper productMapper;

    @Transactional(readOnly = true)
    public CursorPage<ProductDTO> handle(Long cursor, int size) {
        int clampedSize = clamp(size);

        List<Product> fetched = productRepository.findActiveAfterCursor(cursor, clampedSize);

        boolean hasNext = fetched.size() > clampedSize;
        List<Product> pageItems = hasNext ? fetched.subList(0, clampedSize) : fetched;

        List<ProductDTO> items = pageItems.stream()
            .map(productMapper::toDTO)
            .toList();

        Long nextCursor = hasNext
            ? pageItems.get(pageItems.size() - 1).getId().value()
            : null;

        return CursorPage.<ProductDTO>builder()
            .items(items)
            .nextCursor(nextCursor)
            .hasNext(hasNext)
            .size(items.size())
            .build();
    }

    private int clamp(int size) {
        if (size <= 0) return DEFAULT_SIZE;
        if (size < MIN_SIZE) return MIN_SIZE;
        if (size > MAX_SIZE) return MAX_SIZE;
        return size;
    }
}
