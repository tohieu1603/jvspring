package com.example.product_service.interfaces.rest.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import lombok.Data;
import java.math.BigDecimal;
import java.util.List;

@Data
public class CreateVariantRequest {

    @NotBlank @Size(max = 50)
    private String sku;

    @NotNull @DecimalMin("0.01")
    private BigDecimal price;

    @DecimalMin("0")
    private BigDecimal cost;

    @DecimalMin("0")
    private BigDecimal salePrice;

    @Min(0)
    private Integer qty = 0;

    @Size(max = 500)
    private String img;

    @DecimalMin("0")
    private BigDecimal weight;

    @Valid
    private List<AttrReq> attrs;

    @Data
    public static class AttrReq {
        @NotNull
        private Long attrId;
        private Long valId;
        private String valText;
    }
}
