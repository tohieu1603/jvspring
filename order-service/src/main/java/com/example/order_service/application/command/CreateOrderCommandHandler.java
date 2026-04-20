package com.example.order_service.application.command;

import com.example.order_service.application.common.CommandHandler;
import com.example.order_service.application.dto.OrderDTO;
import com.example.order_service.application.service.IdempotencyService;
import com.example.order_service.application.service.OrderDtoMapper;
import com.example.order_service.domain.model.order.IdempotencyRecord;
import com.example.order_service.domain.model.order.Order;
import com.example.order_service.domain.model.order.OrderItem;
import com.example.order_service.domain.model.order.valueobject.AddressId;
import com.example.order_service.domain.model.order.valueobject.IdempotencyKey;
import com.example.order_service.domain.model.order.valueobject.Money;
import com.example.order_service.domain.model.order.valueobject.ProductId;
import com.example.order_service.domain.model.order.valueobject.ProductName;
import com.example.order_service.domain.model.order.valueobject.Quantity;
import com.example.order_service.domain.model.order.valueobject.RecipientName;
import com.example.order_service.domain.model.order.valueobject.RecipientPhone;
import com.example.order_service.domain.model.order.valueobject.ShippingAddress;
import com.example.order_service.domain.model.order.valueobject.UserId;
import com.example.order_service.domain.repository.OrderRepository;
import com.example.order_service.exception.DuplicateOrderException;
import com.example.order_service.exception.ServiceUnavailableException;
import com.example.order_service.infrastructure.client.ProductServiceClient;
import com.example.order_service.infrastructure.client.ProductServiceClient.ProductResponse;
import com.example.order_service.infrastructure.client.UserProfileServiceClient;
import com.example.order_service.infrastructure.client.UserProfileServiceClient.AddressSnapshot;
import com.example.order_service.infrastructure.saga.OrderSagaOrchestrator;
import com.example.order_service.interfaces.rest.dto.CreateOrderRequest;
import com.example.order_service.interfaces.rest.dto.OrderItemRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

@Service
@RequiredArgsConstructor
@Slf4j
public class CreateOrderCommandHandler implements CommandHandler<CreateOrderCommand, OrderDTO> {

    private static final int MAX_ITEM_QUANTITY = 999;

    private final OrderRepository orderRepository;
    private final IdempotencyService idempotencyService;
    private final OrderSagaOrchestrator sagaOrchestrator;
    private final ProductServiceClient productClient;
    private final UserProfileServiceClient userProfileClient;
    private final OrderDtoMapper dtoMapper;

    @Override
    @Transactional
    public OrderDTO handle(CreateOrderCommand command) {
        Long userId = command.getUserId();
        String idempotencyKeyRaw = command.getIdempotencyKey();
        CreateOrderRequest request = command.getRequest();
        String authToken = command.getAuthToken();

        log.info("Creating order for user {} with idempotency key {}", userId, idempotencyKeyRaw);

        Optional<IdempotencyRecord> existingRecord = idempotencyService.findByKey(idempotencyKeyRaw);
        if (existingRecord.isPresent()) {
            Long existingOrderId = existingRecord.get().getOrderIdValue();
            if (existingOrderId != null) {
                log.info("Found existing order {} for idempotency key {}", existingOrderId, idempotencyKeyRaw);
                return dtoMapper.toDTO(orderRepository.findById(existingOrderId)
                        .orElseThrow(() -> new DuplicateOrderException(idempotencyKeyRaw, existingOrderId)));
            }
            throw new DuplicateOrderException(idempotencyKeyRaw, null);
        }

        idempotencyService.createRecord(idempotencyKeyRaw, null, "PROCESSING");

        try {
            AddressSnapshot snap = null;
            if (request.getAddressId() != null) {
                snap = userProfileClient.getAddress(userId, request.getAddressId())
                        .orElseThrow(() -> new ServiceUnavailableException(
                                "Address " + request.getAddressId() + " not found for user " + userId));
            }

            if (snap == null && (request.getShippingAddress() == null || request.getShippingAddress().isBlank())) {
                throw new ServiceUnavailableException("Either addressId or shippingAddress must be provided");
            }

            ShippingAddress shippingAddress = buildShippingAddress(snap, request.getShippingAddress());
            AddressId addressId = snap != null ? AddressId.of(snap.id()) : null;
            RecipientName recipientName = buildRecipientName(snap);
            RecipientPhone recipientPhone = buildRecipientPhone(snap);

            Order order = Order.create(
                    UserId.of(userId),
                    IdempotencyKey.of(idempotencyKeyRaw),
                    shippingAddress,
                    addressId,
                    recipientName,
                    recipientPhone,
                    request.getNotes()
            );

            for (OrderItemRequest itemReq : request.getItems()) {
                int qty = itemReq.getQuantity() != null ? itemReq.getQuantity() : 0;
                if (qty < 1 || qty > MAX_ITEM_QUANTITY) {
                    throw new ServiceUnavailableException(
                            "Quantity for product " + itemReq.getProductId()
                                    + " must be between 1 and " + MAX_ITEM_QUANTITY);
                }

                ProductResponse product = productClient.getProduct(itemReq.getProductId())
                        .orElseThrow(() -> new ServiceUnavailableException(
                                "Product " + itemReq.getProductId() + " not found"));

                if (!Boolean.TRUE.equals(product.active())) {
                    throw new ServiceUnavailableException(
                            "Product " + itemReq.getProductId() + " is not available");
                }

                OrderItem item = OrderItem.create(
                        ProductId.of(product.id()),
                        ProductName.of(product.name()),
                        Money.of(product.price()),
                        Quantity.of(itemReq.getQuantity())
                );

                order.addItem(item);
            }

            order = orderRepository.save(order);
            log.info("Created order {} in PENDING state", order.getIdValue());

            order = sagaOrchestrator.executeCreateOrderSaga(order, authToken);

            idempotencyService.updateRecord(idempotencyKeyRaw, order.getIdValue(), "COMPLETED", null);

            return dtoMapper.toDTO(order);

        } catch (Exception e) {
            idempotencyService.updateRecord(idempotencyKeyRaw, null, "FAILED", e.getMessage());
            throw e;
        }
    }

    private ShippingAddress buildShippingAddress(AddressSnapshot snap, String rawAddress) {
        if (snap != null) {
            String street = snap.street() != null && !snap.street().isBlank()
                    ? snap.street() : (rawAddress != null ? rawAddress : "-");
            String city = snap.city() != null && !snap.city().isBlank() ? snap.city() : "N/A";
            return ShippingAddress.of(street, snap.ward(), snap.district(),
                    city, snap.country(), snap.postalCode());
        }
        // rawAddress only — store as street with placeholder city
        return ShippingAddress.of(rawAddress, null, null, "N/A", null, null);
    }

    private RecipientName buildRecipientName(AddressSnapshot snap) {
        if (snap != null && snap.recipientName() != null && !snap.recipientName().isBlank()) {
            return RecipientName.of(snap.recipientName());
        }
        return null;
    }

    private RecipientPhone buildRecipientPhone(AddressSnapshot snap) {
        if (snap != null && snap.phone() != null && !snap.phone().isBlank()) {
            try {
                return RecipientPhone.of(snap.phone());
            } catch (IllegalArgumentException e) {
                // Non-standard phone from external service — store as null
                return null;
            }
        }
        return null;
    }
}
