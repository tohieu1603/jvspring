package com.example.catalog_service.application.command.product;

import com.example.catalog_service.application.command.Command;
import lombok.Builder;
import lombok.Getter;

import java.util.List;

@Getter
@Builder
public class UpdateProductCommand implements Command<Void> {
    private Long productId;
    private String name;
    private String description;
    private Long categoryId;
    private String brand;
    private String thumbnail;
    private List<String> images;
    private String status;
    private Long updatedBy;
}
