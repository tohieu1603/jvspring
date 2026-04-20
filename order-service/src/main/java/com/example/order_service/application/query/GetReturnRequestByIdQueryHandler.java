package com.example.order_service.application.query;

import com.example.order_service.application.common.QueryHandler;
import com.example.order_service.application.dto.ReturnRequestDTO;
import com.example.order_service.application.service.OrderDtoMapper;
import com.example.order_service.domain.model.order.valueobject.UserId;
import com.example.order_service.domain.repository.ReturnRequestRepository;
import com.example.order_service.exception.ReturnRequestNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class GetReturnRequestByIdQueryHandler implements QueryHandler<GetReturnRequestByIdQuery, ReturnRequestDTO> {

    private final ReturnRequestRepository returnRequestRepository;
    private final OrderDtoMapper dtoMapper;

    @Override
    @Transactional(readOnly = true)
    public ReturnRequestDTO handle(GetReturnRequestByIdQuery query) {
        var rr = returnRequestRepository.findById(query.getReturnRequestId())
                .orElseThrow(() -> new ReturnRequestNotFoundException(query.getReturnRequestId()));

        if (!rr.getUserId().equals(UserId.of(query.getUserId()))) {
            throw new ReturnRequestNotFoundException(query.getReturnRequestId());
        }

        return dtoMapper.toReturnDTO(rr);
    }
}
