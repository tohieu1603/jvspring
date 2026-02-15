package com.example.inventory_service.interfaces.rest.dto;

import jakarta.validation.constraints.*;
import lombok.Data;

@Data
public class CreateInventoryRequest {
    @NotNull
    private Long productId;

    @NotBlank @Size(max = 50)
    private String sku;

    @NotNull @Min(0)
    private Integer quantity;

    @Min(0)
    private Integer minStockLevel;
}
