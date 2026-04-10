package com.example.catalog_service.application.query.product;

import com.example.catalog_service.application.dto.ProductDTO;
import com.example.catalog_service.application.query.Query;
import lombok.Builder;
import lombok.Getter;
import org.springframework.data.domain.Page;

@Getter
@Builder
public class ListProductsQuery implements Query<Page<ProductDTO>> {
    private int page;
    private int size;
    private Long categoryId;
    private String search;
}
