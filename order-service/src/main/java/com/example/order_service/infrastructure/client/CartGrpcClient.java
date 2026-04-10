package com.example.order_service.infrastructure.client;

import com.example.cart_service.grpc.CartGrpcServiceGrpc;
import com.example.cart_service.grpc.CartResponse;
import com.example.cart_service.grpc.ClearCartRequest;
import com.example.cart_service.grpc.GetCartRequest;
import com.example.order_service.exception.EmptyCartException;
import com.example.order_service.exception.ServiceUnavailableException;
import io.grpc.Channel;
import io.grpc.StatusRuntimeException;
import lombok.extern.slf4j.Slf4j;
import net.devh.boot.grpc.client.inject.GrpcClient;
import org.springframework.stereotype.Component;

@Component
@Slf4j
public class CartGrpcClient {

    private final CartGrpcServiceGrpc.CartGrpcServiceBlockingStub stub;

    public CartGrpcClient(@GrpcClient("cart-service") Channel channel) {
        this.stub = CartGrpcServiceGrpc.newBlockingStub(channel);
    }

    /**
     * Fetch cart for the given user via gRPC.
     *
     * @throws EmptyCartException        if the cart has no items
     * @throws ServiceUnavailableException if cart-service is unreachable
     */
    public CartResponse getCart(Long userId) {
        log.info("gRPC getCart request for userId={}", userId);
        try {
            CartResponse response = stub.getCart(
                    GetCartRequest.newBuilder().setUserId(userId).build());

            if (response.getItemsCount() == 0) {
                throw new EmptyCartException();
            }
            return response;
        } catch (EmptyCartException e) {
            throw e;
        } catch (StatusRuntimeException e) {
            log.error("gRPC getCart failed for userId={}: {} - {}", userId,
                    e.getStatus().getCode(), e.getMessage());
            throw new ServiceUnavailableException("Cart service");
        }
    }

    /**
     * Clear cart for the given user via gRPC.
     * Non-critical — logs on failure rather than propagating.
     */
    public void clearCart(Long userId) {
        log.info("gRPC clearCart request for userId={}", userId);
        try {
            stub.clearCart(ClearCartRequest.newBuilder().setUserId(userId).build());
        } catch (StatusRuntimeException e) {
            log.error("gRPC clearCart failed for userId={}: {} - {}", userId,
                    e.getStatus().getCode(), e.getMessage());
            // Non-critical — cart can be cleared manually
        }
    }
}
