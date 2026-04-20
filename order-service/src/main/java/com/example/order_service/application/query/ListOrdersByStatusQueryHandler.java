package com.example.order_service.application.query;

import com.example.order_service.application.common.QueryHandler;
import com.example.order_service.application.dto.OrderDTO;
import com.example.order_service.application.service.OrderDtoMapper;
import com.example.order_service.domain.repository.OrderRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class ListOrdersByStatusQueryHandler implements QueryHandler<ListOrdersByStatusQuery, Page<OrderDTO>> {

    private final OrderRepository orderRepository;
    private final OrderDtoMapper dtoMapper;

    @Override
    @Transactional(readOnly = true)
    public Page<OrderDTO> handle(ListOrdersByStatusQuery query) {
        return orderRepository.findByUserIdAndStatus(query.getUserId(), query.getStatus(), query.getPageable())
                .map(dtoMapper::toDTO);
    }
}
