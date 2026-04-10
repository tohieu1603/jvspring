package com.example.catalog_service.application.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class VariantDTO {
    private Long id;
    private Long prodId;
    private String sku;
    private BigDecimal price;
    private BigDecimal salePrice;
    private BigDecimal cost;
    private int qty;
    private String img;
    private BigDecimal weight;
    private String status;
    private List<VariantAttrDTO> attrs;
}
