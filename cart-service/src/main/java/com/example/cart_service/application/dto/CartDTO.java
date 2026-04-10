package com.example.cart_service.application.dto;

import lombok.*;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CartDTO {
    private Long userId;
    private List<CartItemDTO> items;
    private int totalItems;
    private BigDecimal totalAmount;

    /**
     * Non-blocking warnings surfaced to the client — e.g. items removed because
     * the backing product became inactive, or inventory service being unavailable.
     */
    @Builder.Default
    private List<String> warnings = new ArrayList<>();
}
