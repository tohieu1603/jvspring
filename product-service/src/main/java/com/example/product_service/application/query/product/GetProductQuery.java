package com.example.product_service.application.query.product;

import com.example.product_service.application.dto.ProductDTO;
import com.example.product_service.application.query.Query;
import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class GetProductQuery implements Query<ProductDTO> {
    private Long productId;
    private String slug;
}
