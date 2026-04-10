package com.example.catalog_service.application.query.variant;

import com.example.catalog_service.application.dto.VariantDTO;
import com.example.catalog_service.application.query.Query;
import lombok.Builder;
import lombok.Getter;

import java.util.List;

@Getter
@Builder
public class ListVariantsByProductQuery implements Query<List<VariantDTO>> {
    private Long productId;
}
