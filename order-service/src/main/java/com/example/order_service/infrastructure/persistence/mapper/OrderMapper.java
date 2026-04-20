package com.example.order_service.infrastructure.persistence.mapper;

import com.example.order_service.domain.model.order.Order;
import com.example.order_service.domain.model.order.OrderItem;
import com.example.order_service.domain.model.order.valueobject.AddressId;
import com.example.order_service.domain.model.order.valueobject.IdempotencyKey;
import com.example.order_service.domain.model.order.valueobject.Money;
import com.example.order_service.domain.model.order.valueobject.OrderId;
import com.example.order_service.domain.model.order.valueobject.OrderItemId;
import com.example.order_service.domain.model.order.valueobject.ProductId;
import com.example.order_service.domain.model.order.valueobject.ProductName;
import com.example.order_service.domain.model.order.valueobject.Quantity;
import com.example.order_service.domain.model.order.valueobject.RecipientName;
import com.example.order_service.domain.model.order.valueobject.RecipientPhone;
import com.example.order_service.domain.model.order.valueobject.ReservationId;
import com.example.order_service.domain.model.order.valueobject.ShippingAddress;
import com.example.order_service.domain.model.order.valueobject.UserId;
import com.example.order_service.domain.model.order.valueobject.VoucherCode;
import com.example.order_service.infrastructure.persistence.jpa.entity.OrderItemJpaEntity;
import com.example.order_service.infrastructure.persistence.jpa.entity.OrderJpaEntity;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

@Component
public class OrderMapper {

    public Order toDomain(OrderJpaEntity e) {
        if (e == null) return null;

        List<OrderItem> items = new ArrayList<>();
        if (e.getItems() != null) {
            for (OrderItemJpaEntity ie : e.getItems()) {
                items.add(toItemDomain(ie));
            }
        }

        ShippingAddress shippingAddress = buildShippingAddress(e);
        AddressId addressId = e.getAddressId() != null ? AddressId.of(e.getAddressId()) : null;
        RecipientName recipientName = (e.getRecipientName() != null && !e.getRecipientName().isBlank())
                ? RecipientName.of(e.getRecipientName()) : null;
        RecipientPhone recipientPhone = (e.getRecipientPhone() != null && !e.getRecipientPhone().isBlank())
                ? RecipientPhone.of(e.getRecipientPhone()) : null;
        ReservationId reservationId = ReservationId.ofNullable(e.getReservationId());
        VoucherCode voucherCode = VoucherCode.ofNullable(e.getVoucherCode());

        return Order.reconstitute(
                OrderId.of(e.getId()),
                UserId.of(e.getUserId()),
                IdempotencyKey.of(e.getIdempotencyKey()),
                e.getStatus(),
                Money.of(e.getTotalAmount()),
                shippingAddress,
                addressId,
                recipientName,
                recipientPhone,
                e.getNotes(),
                items,
                e.getVersion(),
                e.getCreatedAt(),
                e.getUpdatedAt(),
                e.getCompletedAt(),
                e.getDeliveredAt(),
                e.getFailureReason(),
                reservationId,
                voucherCode
        );
    }

    public OrderJpaEntity toEntity(Order d) {
        if (d == null) return null;

        ShippingAddress sa = d.getShippingAddress();
        OrderJpaEntity entity = OrderJpaEntity.builder()
                .id(d.getIdValue())
                .userId(d.getUserIdValue())
                .idempotencyKey(d.getIdempotencyKey().getValue())
                .status(d.getStatus())
                .totalAmount(d.getTotalAmount().getValue())
                // Lưu CHỈ street vào cột shipping_address, không phải full line.
                // Full line được render ở OrderDtoMapper khi trả response để tránh double-append
                // qua các roundtrip save/load.
                .shippingAddress(sa != null ? sa.getStreet() : null)
                .addressId(d.getAddressId() != null ? d.getAddressId().getValue() : null)
                .recipientName(d.getRecipientName() != null ? d.getRecipientName().getValue() : null)
                .recipientPhone(d.getRecipientPhone() != null ? d.getRecipientPhone().getValue() : null)
                .ward(sa != null ? sa.getWard() : null)
                .district(sa != null ? sa.getDistrict() : null)
                .city(sa != null ? sa.getCity() : null)
                .country(sa != null ? sa.getCountry() : null)
                .postalCode(sa != null ? sa.getPostalCode() : null)
                .notes(d.getNotes())
                .version(d.getVersion())
                .createdAt(d.getCreatedAt())
                .updatedAt(d.getUpdatedAt())
                .completedAt(d.getCompletedAt())
                .deliveredAt(d.getDeliveredAt())
                .failureReason(d.getFailureReason())
                .reservationId(d.getReservationId() != null ? d.getReservationId().getValue() : null)
                .voucherCode(d.getVoucherCode() != null ? d.getVoucherCode().getValue() : null)
                .build();

        if (d.getItems() != null) {
            List<OrderItemJpaEntity> itemEntities = new ArrayList<>();
            for (OrderItem item : d.getItems()) {
                OrderItemJpaEntity ie = toItemEntity(item);
                ie.setOrder(entity);
                itemEntities.add(ie);
            }
            entity.setItems(itemEntities);
        }
        return entity;
    }

    public OrderItem toItemDomain(OrderItemJpaEntity e) {
        if (e == null) return null;
        OrderItemId itemId = e.getId() != null ? OrderItemId.of(e.getId()) : null;
        return OrderItem.reconstitute(
                itemId,
                ProductId.of(e.getProductId()),
                ProductName.of(e.getProductName()),
                Money.of(e.getUnitPrice()),
                Quantity.of(e.getQuantity())
        );
    }

    public OrderItemJpaEntity toItemEntity(OrderItem d) {
        if (d == null) return null;
        return OrderItemJpaEntity.builder()
                .id(d.getId() != null ? d.getId().getValue() : null)
                .productId(d.getProductId().getValue())
                .productName(d.getProductName().getValue())
                .unitPrice(d.getUnitPrice().getValue())
                .quantity(d.getQuantity().getValue())
                .build();
    }

    private ShippingAddress buildShippingAddress(OrderJpaEntity e) {
        // Build from individual columns if available, else try shippingAddress string
        String street = e.getShippingAddress();
        String city = e.getCity();

        // If we have structured fields, use them
        if (city != null && !city.isBlank()) {
            // Use shippingAddress as street if no separate street column
            String streetVal = (street != null && !street.isBlank()) ? street : "-";
            return ShippingAddress.of(streetVal, e.getWard(), e.getDistrict(),
                    city, e.getCountry(), e.getPostalCode());
        }

        // Fallback: if only composite address string exists, store it as street
        if (street != null && !street.isBlank()) {
            return ShippingAddress.of(street, null, null, "N/A", null, null);
        }

        return null;
    }
}
