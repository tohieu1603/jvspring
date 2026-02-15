package com.example.product_service.application.command.variant;

import com.example.product_service.application.command.Command;
import lombok.Builder;
import lombok.Getter;

import java.math.BigDecimal;

@Getter
@Builder
public class UpdateVariantCommand implements Command<Void> {
    private Long variantId;
    private BigDecimal price;
    private BigDecimal cost;
    private BigDecimal salePrice;
    private Integer qty;
    private String img;
    private BigDecimal weight;
    private String status;
}
