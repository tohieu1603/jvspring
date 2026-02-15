package com.example.product_service.application.command.product;

import com.example.product_service.application.command.Command;
import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class DeleteProductCommand implements Command<Void> {
    private Long productId;
}
