package com.example.order_service.application.query;

import com.example.order_service.application.common.Query;
import com.example.order_service.application.dto.OrderDTO;
import com.example.order_service.domain.model.order.OrderStatus;
import lombok.Value;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

@Value
public class ListOrdersByStatusQuery implements Query<Page<OrderDTO>> {
    Long userId;
    OrderStatus status;
    Pageable pageable;
}
