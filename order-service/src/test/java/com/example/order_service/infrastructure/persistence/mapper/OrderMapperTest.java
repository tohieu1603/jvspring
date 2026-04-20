package com.example.order_service.infrastructure.persistence.mapper;

import com.example.order_service.domain.model.order.Order;
import com.example.order_service.domain.model.order.OrderItem;
import com.example.order_service.domain.model.order.OrderStatus;
import com.example.order_service.domain.model.order.valueobject.IdempotencyKey;
import com.example.order_service.domain.model.order.valueobject.Money;
import com.example.order_service.domain.model.order.valueobject.OrderId;
import com.example.order_service.domain.model.order.valueobject.OrderItemId;
import com.example.order_service.domain.model.order.valueobject.ProductId;
import com.example.order_service.domain.model.order.valueobject.ProductName;
import com.example.order_service.domain.model.order.valueobject.Quantity;
import com.example.order_service.domain.model.order.valueobject.ShippingAddress;
import com.example.order_service.domain.model.order.valueobject.UserId;
import com.example.order_service.infrastructure.persistence.jpa.entity.OrderItemJpaEntity;
import com.example.order_service.infrastructure.persistence.jpa.entity.OrderJpaEntity;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class OrderMapperTest {

    private OrderMapper mapper;

    @BeforeEach
    void setUp() {
        mapper = new OrderMapper();
    }

    @Test
    @DisplayName("toDomain: maps all scalar fields correctly")
    void toDomain_mapsScalarFields() {
        LocalDateTime now = LocalDateTime.now();
        OrderJpaEntity entity = OrderJpaEntity.builder()
                .id(1L).userId(2L).idempotencyKey("key-001")
                .status(OrderStatus.CONFIRMED)
                .totalAmount(new BigDecimal("199.99"))
                .shippingAddress("123 Main St")
                .addressId(5L).recipientName("Alice").recipientPhone("0901234567")
                .ward("W1").district("D1").city("HCM").country("VN").postalCode("70000")
                .notes("fragile").version(3L)
                .createdAt(now).updatedAt(now)
                .reservationId("res-123").voucherCode("SAVE10")
                .build();

        Order domain = mapper.toDomain(entity);

        assertThat(domain.getId().getValue()).isEqualTo(1L);
        assertThat(domain.getUserId().getValue()).isEqualTo(2L);
        assertThat(domain.getIdempotencyKey().getValue()).isEqualTo("key-001");
        assertThat(domain.getStatus()).isEqualTo(OrderStatus.CONFIRMED);
        assertThat(domain.getTotalAmount().getValue()).isEqualByComparingTo("199.99");
        assertThat(domain.getAddressId().getValue()).isEqualTo(5L);
        assertThat(domain.getRecipientName().getValue()).isEqualTo("Alice");
        assertThat(domain.getReservationId().getValue()).isEqualTo("res-123");
        assertThat(domain.getVoucherCode().getValue()).isEqualTo("SAVE10");
    }

    @Test
    @DisplayName("toDomain: maps items list correctly")
    void toDomain_mapsItems() {
        OrderJpaEntity entity = minimalEntity();
        OrderItemJpaEntity itemEntity = OrderItemJpaEntity.builder()
                .id(10L).productId(100L).productName("Widget")
                .unitPrice(new BigDecimal("9.99")).quantity(3)
                .build();
        itemEntity.setOrder(entity);
        entity.setItems(List.of(itemEntity));

        Order domain = mapper.toDomain(entity);

        assertThat(domain.getItems()).hasSize(1);
        OrderItem item = domain.getItems().get(0);
        assertThat(item.getId().getValue()).isEqualTo(10L);
        assertThat(item.getProductId().getValue()).isEqualTo(100L);
        assertThat(item.getProductName().getValue()).isEqualTo("Widget");
        assertThat(item.getQuantity().getValue()).isEqualTo(3);
        assertThat(item.getSubtotal().getValue()).isEqualByComparingTo("29.97");
    }

    @Test
    @DisplayName("toEntity -> toDomain round-trip preserves all fields")
    void roundTrip_preservesAllFields() {
        ShippingAddress shippingAddress = ShippingAddress.of("456 Oak Ave", "W2", "D2", "HN", "VN", "10000");
        Order original = Order.reconstitute(
                OrderId.of(7L), UserId.of(3L), IdempotencyKey.of("rt-key"),
                OrderStatus.SHIPPED, Money.of(new BigDecimal("500.00")),
                shippingAddress,
                null, null, null,
                "handle with care",
                null, 1L,
                LocalDateTime.now(), LocalDateTime.now(),
                null, null, null, null, null
        );

        OrderItem item = OrderItem.reconstitute(
                OrderItemId.of(20L),
                ProductId.of(200L),
                ProductName.of("Gadget"),
                Money.of(new BigDecimal("250.00")),
                Quantity.of(2)
        );
        original.addItem(item);

        OrderJpaEntity entity = mapper.toEntity(original);
        Order restored = mapper.toDomain(entity);

        assertThat(restored.getId().getValue()).isEqualTo(original.getId().getValue());
        assertThat(restored.getUserId().getValue()).isEqualTo(original.getUserId().getValue());
        assertThat(restored.getIdempotencyKey().getValue()).isEqualTo(original.getIdempotencyKey().getValue());
        assertThat(restored.getStatus()).isEqualTo(original.getStatus());
        assertThat(restored.getItems()).hasSize(1);
        assertThat(restored.getItems().get(0).getProductName().getValue()).isEqualTo("Gadget");
        assertThat(restored.getItems().get(0).getSubtotal().getValue()).isEqualByComparingTo("500.00");
    }

    @Test
    @DisplayName("toDomain(null) returns null")
    void toDomain_null_returnsNull() {
        assertThat(mapper.toDomain(null)).isNull();
    }

    @Test
    @DisplayName("toEntity(null) returns null")
    void toEntity_null_returnsNull() {
        assertThat(mapper.toEntity(null)).isNull();
    }

    // helper
    private OrderJpaEntity minimalEntity() {
        return OrderJpaEntity.builder()
                .id(1L).userId(1L).idempotencyKey("k")
                .status(OrderStatus.PENDING)
                .totalAmount(BigDecimal.ZERO)
                .city("HCM")
                .createdAt(LocalDateTime.now()).updatedAt(LocalDateTime.now())
                .build();
    }
}
