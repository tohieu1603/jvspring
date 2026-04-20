package com.example.order_service.infrastructure.persistence;

import com.example.order_service.domain.model.order.Order;
import com.example.order_service.domain.model.order.OrderStatus;
import com.example.order_service.domain.repository.OrderRepository;
import com.example.order_service.infrastructure.persistence.jpa.repository.OrderJpaRepository;
import com.example.order_service.infrastructure.persistence.mapper.OrderMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;
import org.springframework.data.domain.PageImpl;

@Repository
@RequiredArgsConstructor
public class OrderRepositoryImpl implements OrderRepository {

    private final OrderJpaRepository jpaRepository;
    private final OrderMapper mapper;

    @Override
    public Order save(Order order) {
        return mapper.toDomain(jpaRepository.save(mapper.toEntity(order)));
    }

    @Override
    public Optional<Order> findById(Long id) {
        return jpaRepository.findById(id).map(mapper::toDomain);
    }

    @Override
    public Optional<Order> findByIdWithLock(Long id) {
        return jpaRepository.findByIdWithLock(id).map(mapper::toDomain);
    }

    @Override
    public Page<Order> findByUserId(Long userId, Pageable pageable) {
        Page<Long> idPage = jpaRepository.findOrderIdsByUserId(userId, pageable);
        if (idPage.isEmpty()) {
            return Page.empty(pageable);
        }
        
        List<OrderJpaEntity> entities = jpaRepository.findAllByIdsWithItems(idPage.getContent());
        Map<Long, OrderJpaEntity> entityMap = entities.stream()
                .collect(Collectors.toMap(OrderJpaEntity::getId, e -> e));
                
        List<Order> orders = idPage.getContent().stream()
                .map(entityMap::get)
                .map(mapper::toDomain)
                .toList();
                
        return new PageImpl<>(orders, pageable, idPage.getTotalElements());
    }

    @Override
    public Page<Order> findByUserIdAndStatus(Long userId, OrderStatus status, Pageable pageable) {
        Page<Long> idPage = jpaRepository.findOrderIdsByUserIdAndStatus(userId, status, pageable);
        if (idPage.isEmpty()) {
            return Page.empty(pageable);
        }
        
        List<OrderJpaEntity> entities = jpaRepository.findAllByIdsWithItems(idPage.getContent());
        Map<Long, OrderJpaEntity> entityMap = entities.stream()
                .collect(Collectors.toMap(OrderJpaEntity::getId, e -> e));
                
        List<Order> orders = idPage.getContent().stream()
                .map(entityMap::get)
                .map(mapper::toDomain)
                .toList();
                
        return new PageImpl<>(orders, pageable, idPage.getTotalElements());
    }

    @Override
    public List<Long> findIdsByUserIdAfterCursor(Long userId, Long cursor, Pageable limit) {
        return jpaRepository.findIdsByUserIdAfterCursor(userId, cursor, limit);
    }

    @Override
    public List<Order> findAllByIdsWithItems(List<Long> ids) {
        return jpaRepository.findAllByIdsWithItems(ids).stream().map(mapper::toDomain).toList();
    }

    @Override
    public boolean existsByUserIdAndProductIdAndStatusIn(Long userId, Long productId, Collection<OrderStatus> statuses) {
        return jpaRepository.existsByUserIdAndProductIdAndStatusIn(userId, productId, statuses);
    }
}
