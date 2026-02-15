package com.example.product_service.interfaces.rest.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import lombok.Data;
import java.math.BigDecimal;
import java.util.List;

@Data
public class CreateProductRequest {

    @NotBlank @Size(max = 200)
    private String name;

    @Size(max = 200)
    private String slug; // auto-generated if not provided

    @Size(max = 2000)
    private String desc;

    private Long catId;

    @Size(max = 100)
    private String brand;

    @Size(max = 500)
    private String thumb;

    private List<String> images;

    @Valid
    private List<VariantReq> variants;

    @Data
    public static class VariantReq {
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
    }

    @Data
    public static class AttrReq {
        @NotNull
        private Long attrId;

        private Long valId;    // for SELECT type
        private String valText; // for TEXT/NUMBER type
    }
}
