package com.example.order_service.application.command;

import com.example.order_service.application.common.Command;
import com.example.order_service.application.dto.ReturnRequestDTO;
import com.example.order_service.interfaces.rest.dto.CreateReturnRequest;
import lombok.Value;

@Value
public class RequestReturnCommand implements Command<ReturnRequestDTO> {
    Long userId;
    Long orderId;
    CreateReturnRequest request;
}
