package com.example.order_service.application.query;

import com.example.order_service.application.common.Query;
import com.example.order_service.application.dto.ReturnRequestDTO;
import lombok.Value;

@Value
public class GetReturnRequestByIdQuery implements Query<ReturnRequestDTO> {
    Long userId;
    Long returnRequestId;
}
