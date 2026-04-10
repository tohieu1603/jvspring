package com.example.catalog_service.application.query.product;

import com.example.catalog_service.application.dto.ProductDTO;
import com.example.catalog_service.application.query.Query;
import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class GetProductQuery implements Query<ProductDTO> {
    private Long productId;
    private String slug;
}
