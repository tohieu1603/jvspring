package com.example.order_service.application.command;

import com.example.order_service.application.common.Command;
import com.example.order_service.application.dto.OrderDTO;
import lombok.Value;

@Value
public class CancelOrderCommand implements Command<OrderDTO> {
    Long userId;
    Long orderId;
}
