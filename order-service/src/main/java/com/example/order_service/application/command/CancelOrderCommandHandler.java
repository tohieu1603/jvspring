package com.example.order_service.application.command;

import com.example.order_service.application.common.CommandHandler;
import com.example.order_service.application.dto.OrderDTO;
import com.example.order_service.application.service.OrderDtoMapper;
import com.example.order_service.domain.model.order.Order;
import com.example.order_service.domain.model.order.valueobject.UserId;
import com.example.order_service.domain.repository.OrderRepository;
import com.example.order_service.exception.OrderNotFoundException;
import com.example.order_service.exception.OrderNotCancellableException;
import com.example.order_service.infrastructure.saga.OrderSagaOrchestrator;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Slf4j
public class CancelOrderCommandHandler implements CommandHandler<CancelOrderCommand, OrderDTO> {

    private final OrderRepository orderRepository;
    private final OrderSagaOrchestrator sagaOrchestrator;
    private final OrderDtoMapper dtoMapper;

    @Override
    @Transactional
    public OrderDTO handle(CancelOrderCommand command) {
        Order order = orderRepository.findByIdWithLock(command.getOrderId())
                .orElseThrow(() -> new OrderNotFoundException(command.getOrderId()));

        if (!order.getUserId().equals(UserId.of(command.getUserId()))) {
            throw new OrderNotFoundException(command.getOrderId());
        }

        if (!order.canBeCancelled()) {
            throw new OrderNotCancellableException(command.getOrderId(), order.getStatus());
        }

        sagaOrchestrator.executeCancelOrderSaga(order);

        return dtoMapper.toDTO(order);
    }
}
