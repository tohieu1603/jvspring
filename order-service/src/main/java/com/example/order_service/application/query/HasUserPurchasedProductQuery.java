package com.example.order_service.application.query;

import com.example.order_service.application.common.Query;
import lombok.Value;

@Value
public class HasUserPurchasedProductQuery implements Query<Boolean> {
    Long userId;
    Long productId;
}
