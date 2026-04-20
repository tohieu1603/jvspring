package com.example.order_service.application.query;

import com.example.order_service.application.common.QueryHandler;
import com.example.order_service.application.dto.OrderDTO;
import com.example.order_service.application.service.OrderDtoMapper;
import com.example.order_service.domain.model.order.Order;
import com.example.order_service.domain.repository.OrderRepository;
import com.microservices.common.dto.CursorPage;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class ListOrdersCursorQueryHandler implements QueryHandler<ListOrdersCursorQuery, CursorPage<OrderDTO>> {

    private final OrderRepository orderRepository;
    private final OrderDtoMapper dtoMapper;

    @Override
    @Transactional(readOnly = true)
    public CursorPage<OrderDTO> handle(ListOrdersCursorQuery query) {
        int clampedSize = Math.max(1, Math.min(query.getSize(), 100));
        long safeCursor = query.getCursor() != null ? query.getCursor() : Long.MAX_VALUE;

        List<Long> ids = orderRepository.findIdsByUserIdAfterCursor(
                query.getUserId(), safeCursor, PageRequest.ofSize(clampedSize + 1));

        boolean hasNext = ids.size() > clampedSize;
        List<Long> pageIds = hasNext ? ids.subList(0, clampedSize) : ids;

        if (pageIds.isEmpty()) {
            return CursorPage.<OrderDTO>builder()
                    .items(List.of()).nextCursor(null).hasNext(false).size(0).build();
        }

        List<Order> pageItems = orderRepository.findAllByIdsWithItems(pageIds);
        List<OrderDTO> items = pageItems.stream().map(dtoMapper::toDTO).toList();
        Long nextCursor = hasNext ? pageIds.get(pageIds.size() - 1) : null;

        return CursorPage.<OrderDTO>builder()
                .items(items)
                .nextCursor(nextCursor)
                .hasNext(hasNext)
                .size(items.size())
                .build();
    }
}
