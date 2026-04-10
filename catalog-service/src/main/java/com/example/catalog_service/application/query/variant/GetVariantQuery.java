package com.example.catalog_service.application.query.variant;

import com.example.catalog_service.application.dto.VariantDTO;
import com.example.catalog_service.application.query.Query;
import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class GetVariantQuery implements Query<VariantDTO> {
    private Long variantId;
    private String sku;
}
