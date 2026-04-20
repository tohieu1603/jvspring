package com.example.cart_service.grpc;

import com.example.cart_service.dto.CartDTO;
import com.example.cart_service.service.CartService;
import io.grpc.stub.StreamObserver;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import net.devh.boot.grpc.server.service.GrpcService;

import java.util.List;

@GrpcService
@RequiredArgsConstructor
@Slf4j
public class CartGrpcServiceImpl extends CartGrpcServiceGrpc.CartGrpcServiceImplBase {

    private final CartService cartService;

    @Override
    public void getCart(GetCartRequest request, StreamObserver<CartResponse> responseObserver) {
        log.info("Received gRPC GetCart request for userId: {}", request.getUserId());
        try {
            CartDTO cartDTO = cartService.getCart(request.getUserId());

            List<CartItem> grpcItems = cartDTO.getItems().stream()
                    .map(dto -> CartItem.newBuilder()
                            .setProductId(dto.getProductId())
                            .setProductName(dto.getProductName() != null ? dto.getProductName() : "")
                            .setQuantity(dto.getQuantity() != null ? dto.getQuantity() : 0)
                            .setUnitPrice(dto.getUnitPrice() != null ? dto.getUnitPrice().doubleValue() : 0.0)
                            .setVariantId(dto.getVariantId() != null ? dto.getVariantId() : 0L)
                            .setVariantSku(dto.getVariantSku() != null ? dto.getVariantSku() : "")
                            .setVariantImage(dto.getVariantImage() != null ? dto.getVariantImage() : "")
                            .build())
                    .toList();

            CartResponse response = CartResponse.newBuilder()
                    .setUserId(cartDTO.getUserId())
                    .addAllItems(grpcItems)
                    .setTotalAmount(cartDTO.getTotalAmount() != null ? cartDTO.getTotalAmount().doubleValue() : 0.0)
                    .build();

            responseObserver.onNext(response);
            responseObserver.onCompleted();
        } catch (Exception e) {
            log.error("Error processing gRPC GetCart request for userId: {}", request.getUserId(), e);
            responseObserver.onError(io.grpc.Status.INTERNAL
                    .withDescription(e.getMessage())
                    .withCause(e)
                    .asRuntimeException());
        }
    }

    @Override
    public void clearCart(ClearCartRequest request, StreamObserver<ClearCartResponse> responseObserver) {
        log.info("Received gRPC ClearCart request for userId: {}", request.getUserId());
        try {
            cartService.clearCart(request.getUserId());

            ClearCartResponse response = ClearCartResponse.newBuilder()
                    .setSuccess(true)
                    .build();

            responseObserver.onNext(response);
            responseObserver.onCompleted();
        } catch (Exception e) {
            log.error("Error processing gRPC ClearCart request for userId: {}", request.getUserId(), e);
            responseObserver.onError(io.grpc.Status.INTERNAL
                    .withDescription(e.getMessage())
                    .withCause(e)
                    .asRuntimeException());
        }
    }
}
