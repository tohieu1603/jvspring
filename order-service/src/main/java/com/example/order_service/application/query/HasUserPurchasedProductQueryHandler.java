package com.example.order_service.application.query;

import com.example.order_service.application.common.QueryHandler;
import com.example.order_service.domain.model.order.OrderStatus;
import com.example.order_service.domain.repository.OrderRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Set;

@Service
@RequiredArgsConstructor
public class HasUserPurchasedProductQueryHandler implements QueryHandler<HasUserPurchasedProductQuery, Boolean> {

    private final OrderRepository orderRepository;

    @Override
    @Transactional(readOnly = true)
    public Boolean handle(HasUserPurchasedProductQuery query) {
        Set<OrderStatus> eligibleStatuses = Set.of(OrderStatus.DELIVERED, OrderStatus.CONFIRMED);
        return orderRepository.existsByUserIdAndProductIdAndStatusIn(
                query.getUserId(), query.getProductId(), eligibleStatuses);
    }
}
