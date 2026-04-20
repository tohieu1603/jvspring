package com.example.order_service.application.command;

import com.example.order_service.application.common.Command;
import com.example.order_service.application.dto.OrderDTO;
import com.example.order_service.interfaces.rest.dto.CreateOrderFromCartRequest;
import lombok.Value;

@Value
public class CreateOrderFromCartCommand implements Command<OrderDTO> {
    Long userId;
    String idempotencyKey;
    CreateOrderFromCartRequest request;
    String authToken;
}
