package com.example.order_service.application.query;

import com.example.order_service.application.common.Query;
import com.example.order_service.application.dto.ReturnRequestDTO;
import lombok.Value;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

@Value
public class ListUserReturnRequestsQuery implements Query<Page<ReturnRequestDTO>> {
    Long userId;
    Pageable pageable;
}
