package com.example.order_service.domain.repository;

import com.example.order_service.domain.model.order.Order;
import com.example.order_service.domain.model.order.OrderStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface OrderRepository {

    Order save(Order order);

    Optional<Order> findById(Long id);

    Optional<Order> findByIdWithLock(Long id);

    Page<Order> findByUserId(Long userId, Pageable pageable);

    Page<Order> findByUserIdAndStatus(Long userId, OrderStatus status, Pageable pageable);

    List<Long> findIdsByUserIdAfterCursor(Long userId, Long cursor, Pageable limit);

    List<Order> findAllByIdsWithItems(List<Long> ids);

    boolean existsByUserIdAndProductIdAndStatusIn(Long userId, Long productId, Collection<OrderStatus> statuses);
}
