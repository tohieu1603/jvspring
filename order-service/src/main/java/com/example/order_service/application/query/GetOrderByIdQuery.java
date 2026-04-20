package com.example.order_service.application.query;

import com.example.order_service.application.common.Query;
import com.example.order_service.application.dto.OrderDTO;
import lombok.Value;

@Value
public class GetOrderByIdQuery implements Query<OrderDTO> {
    Long userId;
    Long orderId;
}
