package com.example.product_service.application.query.product;

import com.example.product_service.application.dto.ProductDTO;
import com.example.product_service.application.query.Query;
import lombok.Builder;
import lombok.Getter;

import java.util.List;

@Getter
@Builder
public class GetProductsByIdsQuery implements Query<List<ProductDTO>> {
    private List<Long> productIds;
}
