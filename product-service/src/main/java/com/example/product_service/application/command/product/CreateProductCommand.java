package com.example.product_service.application.command.product;

import com.example.product_service.application.command.Command;
import lombok.Builder;
import lombok.Getter;

import java.math.BigDecimal;
import java.util.List;

@Getter
@Builder
public class CreateProductCommand implements Command<Long> {
    private String name;
    private String description;
    private Long categoryId;
    private String brand;
    private String thumbnail;
    private List<String> images;
    private List<VariantCmd> variants;
    private Long createdBy;
    private String authToken; // For service-to-service communication

    @Getter
    @Builder
    public static class VariantCmd {
        private String sku;
        private BigDecimal price;
        private BigDecimal cost;
        private BigDecimal salePrice;
        private Integer qty;
        private String img;
        private BigDecimal weight;
        private List<AttrCmd> attrs;
    }

    @Getter
    @Builder
    public static class AttrCmd {
        private Long attrId;
        private Long valId;
        private String valText;
    }
}
