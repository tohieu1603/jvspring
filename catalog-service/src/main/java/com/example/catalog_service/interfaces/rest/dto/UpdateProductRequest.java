package com.example.catalog_service.interfaces.rest.dto;

import jakarta.validation.constraints.*;
import lombok.Data;
import java.util.List;

@Data
public class UpdateProductRequest {

    @Size(max = 200)
    private String name;

    @Size(max = 2000)
    private String desc;

    private Long catId;

    @Size(max = 100)
    private String brand;

    @Size(max = 500)
    private String thumb;

    private List<String> images;

    private String status; // ACTIVE, INACTIVE, DRAFT
}
