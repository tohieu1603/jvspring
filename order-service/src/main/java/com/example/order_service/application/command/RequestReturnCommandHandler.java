package com.example.order_service.application.command;

import com.example.order_service.application.common.CommandHandler;
import com.example.order_service.application.dto.ReturnRequestDTO;
import com.example.order_service.application.service.OrderDtoMapper;
import com.example.order_service.domain.model.order.Order;
import com.example.order_service.domain.model.order.OrderStatus;
import com.example.order_service.domain.model.order.ReturnRequest;
import com.example.order_service.domain.model.order.valueobject.OrderId;
import com.example.order_service.domain.model.order.valueobject.RefundAmount;
import com.example.order_service.domain.model.order.valueobject.ReturnReason;
import com.example.order_service.domain.model.order.valueobject.UserId;
import com.example.order_service.domain.repository.OrderRepository;
import com.example.order_service.domain.repository.ReturnRequestRepository;
import com.example.order_service.domain.service.OrderDomainService;
import com.example.order_service.exception.OrderNotFoundException;
import com.example.order_service.exception.ServiceUnavailableException;
import com.example.order_service.interfaces.rest.dto.CreateReturnRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
@Slf4j
public class RequestReturnCommandHandler implements CommandHandler<RequestReturnCommand, ReturnRequestDTO> {

    private final OrderRepository orderRepository;
    private final ReturnRequestRepository returnRequestRepository;
    private final OrderDomainService orderDomainService;
    private final OrderDtoMapper dtoMapper;

    @Override
    @Transactional
    public ReturnRequestDTO handle(RequestReturnCommand command) {
        Long userId = command.getUserId();
        Long orderId = command.getOrderId();
        CreateReturnRequest request = command.getRequest();

        Order order = orderRepository.findByIdWithLock(orderId)
                .orElseThrow(() -> new OrderNotFoundException(orderId));

        if (!order.getUserId().equals(UserId.of(userId))) {
            throw new OrderNotFoundException(orderId);
        }

        if (order.getStatus() != OrderStatus.DELIVERED) {
            throw new ServiceUnavailableException("Order " + orderId + " is not in DELIVERED status");
        }

        orderDomainService.validateReturnWindow(order);

        List<ReturnRequest> pendingReturns = returnRequestRepository
                .findByOrderIdAndStatus(orderId, ReturnRequest.ReturnStatus.PENDING);
        if (!pendingReturns.isEmpty()) {
            throw new ServiceUnavailableException(
                    "A pending return request already exists for order " + orderId);
        }

        // Validate refund amount against order total
        if (request.getRefundAmount() != null
                && request.getRefundAmount().compareTo(order.getTotalAmount().getValue()) > 0) {
            throw new ServiceUnavailableException("Refund amount exceeds order total");
        }

        String imagesJson = dtoMapper.toJson(request.getImages());
        RefundAmount refundAmount = request.getRefundAmount() != null
                ? RefundAmount.of(request.getRefundAmount()) : null;
        ReturnReason reason = ReturnReason.of(request.getReason());

        ReturnRequest returnRequest = ReturnRequest.create(
                OrderId.of(orderId),
                UserId.of(userId),
                reason,
                request.getReturnType(),
                refundAmount,
                imagesJson
        );

        returnRequest = returnRequestRepository.save(returnRequest);
        log.info("Return request {} created for order {} by user {}",
                returnRequest.getIdValue(), orderId, userId);

        return dtoMapper.toReturnDTO(returnRequest);
    }
}
