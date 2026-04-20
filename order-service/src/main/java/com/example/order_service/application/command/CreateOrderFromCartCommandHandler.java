package com.example.order_service.application.command;

import com.example.order_service.application.common.CommandHandler;
import com.example.order_service.application.dto.OrderDTO;
import com.example.order_service.exception.EmptyCartException;
import com.example.cart_service.grpc.CartItem;
import com.example.cart_service.grpc.CartResponse;
import com.example.order_service.infrastructure.client.CartGrpcClient;
import com.example.order_service.interfaces.rest.dto.CreateOrderRequest;
import com.example.order_service.interfaces.rest.dto.OrderItemRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
@Slf4j
public class CreateOrderFromCartCommandHandler implements CommandHandler<CreateOrderFromCartCommand, OrderDTO> {

    private final CartGrpcClient cartClient;
    private final CreateOrderCommandHandler createOrderCommandHandler;

    @Override
    @Transactional
    public OrderDTO handle(CreateOrderFromCartCommand command) {
        log.info("Creating order from cart for user {}", command.getUserId());

        CartResponse cartResponse = cartClient.getCart(command.getUserId());
        List<CartItem> cartItems = cartResponse.getItemsList();

        if (cartItems.isEmpty()) {
            throw new EmptyCartException();
        }

        List<OrderItemRequest> orderItems = cartItems.stream()
                .map(item -> OrderItemRequest.builder()
                        .productId(item.getProductId())
                        .quantity(item.getQuantity())
                        .build())
                .toList();

        CreateOrderRequest orderRequest = CreateOrderRequest.builder()
                .items(orderItems)
                .addressId(command.getRequest().getAddressId())
                .shippingAddress(command.getRequest().getShippingAddress())
                .notes(command.getRequest().getNotes())
                .build();

        return createOrderCommandHandler.handle(new CreateOrderCommand(
                command.getUserId(),
                command.getIdempotencyKey(),
                orderRequest,
                command.getAuthToken()));
    }
}
