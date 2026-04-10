package com.example.order_service.infrastructure.client;

import java.util.List;

import com.example.inventory_service.grpc.CheckStockRequest;
import com.example.inventory_service.grpc.CheckStockResponse;
import com.example.inventory_service.grpc.ConfirmReservationRequest;
import com.example.inventory_service.grpc.InventoryGrpcServiceGrpc;
import com.example.inventory_service.grpc.ReleaseStockRequest;
import com.example.inventory_service.grpc.ReserveItem;
import com.example.inventory_service.grpc.ReserveStockRequest;
import com.example.inventory_service.grpc.ReserveStockResponse;

import io.grpc.Channel;
import lombok.extern.slf4j.Slf4j;
import net.devh.boot.grpc.client.inject.GrpcClient;
import org.springframework.stereotype.Component;

@Component
@Slf4j
public class InventoryGrpcClient {

    private final InventoryGrpcServiceGrpc.InventoryGrpcServiceBlockingStub stub;

    public InventoryGrpcClient(@GrpcClient("inventory-service") Channel channel) {
        this.stub = InventoryGrpcServiceGrpc.newBlockingStub(channel);
    }

    /**
     * Reserve stock for an order via gRPC.
     * Returns the reservation ID (orderId echo from the server).
     */
    public String reserveStock(Long orderId, List<InventoryServiceClient.ReservationItem> items) {
        log.debug("gRPC reserveStock: orderId={}, items={}", orderId, items.size());

        ReserveStockRequest.Builder requestBuilder = ReserveStockRequest.newBuilder()
                .setOrderId(orderId);

        for (InventoryServiceClient.ReservationItem item : items) {
            requestBuilder.addItems(ReserveItem.newBuilder()
                    .setProductId(item.productId())
                    .setQuantity(item.quantity())
                    .build());
        }

        ReserveStockResponse response = stub.reserveStock(requestBuilder.build());

        if (!response.getSuccess()) {
            throw new RuntimeException("gRPC reserveStock failed: " + response.getErrorMessage());
        }

        return response.getReservationId();
    }

    /**
     * Confirm a reservation (order completed).
     */
    public void confirmReservation(String reservationId) {
        log.debug("gRPC confirmReservation: reservationId={}", reservationId);
        stub.confirmReservation(ConfirmReservationRequest.newBuilder()
                .setReservationId(reservationId)
                .build());
    }

    /**
     * Release a reservation (saga compensation).
     */
    public void releaseReservation(String reservationId) {
        log.debug("gRPC releaseReservation: reservationId={}", reservationId);
        stub.releaseStock(ReleaseStockRequest.newBuilder()
                .setReservationId(reservationId)
                .build());
    }

    /**
     * Check stock availability for a product.
     */
    public boolean checkStock(Long productId, int quantity) {
        log.debug("gRPC checkStock: productId={}, quantity={}", productId, quantity);
        CheckStockResponse response = stub.checkStock(CheckStockRequest.newBuilder()
                .setProductId(productId)
                .setQuantity(quantity)
                .build());
        return response.getAvailable();
    }
}
