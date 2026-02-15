package com.example.product_service.application.command.variant;

import com.example.product_service.application.command.Command;
import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class UpdateStockCommand implements Command<Integer> {
    private Long variantId;
    private int delta;
}
