package com.example.order_service.application.query;

import com.example.order_service.application.common.QueryHandler;
import com.example.order_service.application.dto.OrderDTO;
import com.example.order_service.application.service.OrderDtoMapper;
import com.example.order_service.domain.repository.OrderRepository;
import com.example.order_service.exception.OrderNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class GetOrderByIdInternalQueryHandler implements QueryHandler<GetOrderByIdInternalQuery, OrderDTO> {

    private final OrderRepository orderRepository;
    private final OrderDtoMapper dtoMapper;

    @Override
    @Transactional(readOnly = true)
    public OrderDTO handle(GetOrderByIdInternalQuery query) {
        return dtoMapper.toDTO(orderRepository.findById(query.getOrderId())
                .orElseThrow(() -> new OrderNotFoundException(query.getOrderId())));
    }
}
