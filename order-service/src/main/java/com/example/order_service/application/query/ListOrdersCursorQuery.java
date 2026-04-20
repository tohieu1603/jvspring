package com.example.order_service.application.query;

import com.example.order_service.application.common.Query;
import com.example.order_service.application.dto.OrderDTO;
import com.microservices.common.dto.CursorPage;
import lombok.Value;

@Value
public class ListOrdersCursorQuery implements Query<CursorPage<OrderDTO>> {
    Long userId;
    Long cursor;
    int size;
}
