package com.example.wishlist_service.dto;

import java.math.BigDecimal;
import java.time.Instant;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class WishlistItemDTO {

    private Long id;
    private Long userId;
    private String productId;
    private String productName;
    private String productImageUrl;
    private BigDecimal productPrice;
    private Instant createdAt;
}
