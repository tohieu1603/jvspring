package com.example.product_service.application.command.variant;

import com.example.product_service.application.command.Command;
import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class DeleteVariantCommand implements Command<Void> {
    private Long variantId;
}
