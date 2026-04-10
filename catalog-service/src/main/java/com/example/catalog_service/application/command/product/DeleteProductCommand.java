package com.example.catalog_service.application.command.product;

import com.example.catalog_service.application.command.Command;
import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class DeleteProductCommand implements Command<Void> {
    private Long productId;
    private Long deletedBy;
}
