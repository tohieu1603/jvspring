package com.example.product_service.application.dto;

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
public class ProductDTO {
    private Long id;
    private String name;
    private String slug;
    private String desc;
    private Long catId;
    private String brand;
    private String thumb;
    private List<String> images;
    private String status;
    private PriceRange priceRange;
    private int variantCount;
    private List<VariantDTO> variants;

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class PriceRange {
        private BigDecimal min;
        private BigDecimal max;

        public boolean isSinglePrice() {
            return min != null && max != null && min.compareTo(max) == 0;
        }
    }
}
