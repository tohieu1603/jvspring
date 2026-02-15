package com.example.product_service.interfaces.rest.dto;

import jakarta.validation.constraints.*;
import lombok.Data;
import java.math.BigDecimal;

@Data
public class UpdateVariantRequest {

    @DecimalMin("0.01")
    private BigDecimal price;

    @DecimalMin("0")
    private BigDecimal cost;

    @DecimalMin("0")
    private BigDecimal salePrice;

    @Min(0)
    private Integer qty;

    @Size(max = 500)
    private String img;

    @DecimalMin("0")
    private BigDecimal weight;

    private String status; // ACTIVE, INACTIVE, OUT_OF_STOCK
}
