package com.example.cart_service.application.dto;

import lombok.*;
import java.math.BigDecimal;
import java.util.Map;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CatalogVariantDTO {
    private Long variantId;
    private Long productId;
    private String productName;
    private String sku;
    private BigDecimal price;
    private BigDecimal salePrice;
    private int qty;
    private String img;
    private String status;
    private Map<String, String> attrs;

    public boolean isActive() {
        return "ACTIVE".equals(status);
    }

    public BigDecimal getEffectivePrice() {
        if (salePrice != null && price != null && salePrice.compareTo(price) < 0) {
            return salePrice;
        }
        return price;
    }
}
