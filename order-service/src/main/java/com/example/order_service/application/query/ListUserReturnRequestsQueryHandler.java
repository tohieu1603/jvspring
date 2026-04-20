package com.example.order_service.application.query;

import com.example.order_service.application.common.QueryHandler;
import com.example.order_service.application.dto.ReturnRequestDTO;
import com.example.order_service.application.service.OrderDtoMapper;
import com.example.order_service.domain.repository.ReturnRequestRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class ListUserReturnRequestsQueryHandler implements QueryHandler<ListUserReturnRequestsQuery, Page<ReturnRequestDTO>> {

    private final ReturnRequestRepository returnRequestRepository;
    private final OrderDtoMapper dtoMapper;

    @Override
    @Transactional(readOnly = true)
    public Page<ReturnRequestDTO> handle(ListUserReturnRequestsQuery query) {
        return returnRequestRepository.findByUserId(query.getUserId(), query.getPageable())
                .map(dtoMapper::toReturnDTO);
    }
}
