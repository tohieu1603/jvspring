package com.example.order_service.application.query;

import com.example.order_service.application.common.QueryHandler;
import com.example.order_service.application.dto.OrderDTO;
import com.example.order_service.application.service.OrderDtoMapper;
import com.example.order_service.domain.model.order.Order;
import com.example.order_service.domain.model.order.valueobject.UserId;
import com.example.order_service.domain.repository.OrderRepository;
import com.example.order_service.exception.OrderNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class GetOrderByIdQueryHandler implements QueryHandler<GetOrderByIdQuery, OrderDTO> {

    private final OrderRepository orderRepository;
    private final OrderDtoMapper dtoMapper;

    @Override
    @Transactional(readOnly = true)
    public OrderDTO handle(GetOrderByIdQuery query) {
        Order order = orderRepository.findById(query.getOrderId())
                .orElseThrow(() -> new OrderNotFoundException(query.getOrderId()));

        if (!order.getUserId().equals(UserId.of(query.getUserId()))) {
            throw new OrderNotFoundException(query.getOrderId());
        }

        return dtoMapper.toDTO(order);
    }
}
