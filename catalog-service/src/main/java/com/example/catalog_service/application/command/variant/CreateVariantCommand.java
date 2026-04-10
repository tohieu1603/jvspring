package com.example.catalog_service.application.command.variant;

import com.example.catalog_service.application.command.Command;
import lombok.Builder;
import lombok.Getter;

import java.math.BigDecimal;
import java.util.List;

@Getter
@Builder
public class CreateVariantCommand implements Command<Long> {
    private Long productId;
    private String sku;
    private BigDecimal price;
    private BigDecimal cost;
    private BigDecimal salePrice;
    private Integer qty;
    private String img;
    private BigDecimal weight;
    private List<AttrCmd> attrs;

    @Getter
    @Builder
    public static class AttrCmd {
        private Long attrId;
        private Long valId;
        private String valText;
    }
}
