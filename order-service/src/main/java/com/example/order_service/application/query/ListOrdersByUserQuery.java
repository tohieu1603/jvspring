package com.example.order_service.application.query;

import com.example.order_service.application.common.Query;
import com.example.order_service.application.dto.OrderDTO;
import lombok.Value;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

@Value
public class ListOrdersByUserQuery implements Query<Page<OrderDTO>> {
    Long userId;
    Pageable pageable;
}
