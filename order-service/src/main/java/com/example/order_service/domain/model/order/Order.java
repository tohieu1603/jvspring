package com.example.order_service.domain.model.order;

import com.example.order_service.domain.model.order.valueobject.AddressId;
import com.example.order_service.domain.model.order.valueobject.IdempotencyKey;
import com.example.order_service.domain.model.order.valueobject.Money;
import com.example.order_service.domain.model.order.valueobject.OrderId;
import com.example.order_service.domain.model.order.valueobject.RecipientName;
import com.example.order_service.domain.model.order.valueobject.RecipientPhone;
import com.example.order_service.domain.model.order.valueobject.ReservationId;
import com.example.order_service.domain.model.order.valueobject.ShippingAddress;
import com.example.order_service.domain.model.order.valueobject.UserId;
import com.example.order_service.domain.model.order.valueobject.VoucherCode;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.ToString;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

@Getter
@EqualsAndHashCode(onlyExplicitlyIncluded = true)
@ToString(of = {"id", "userId", "status", "totalAmount"})
public class Order {

    @EqualsAndHashCode.Include
    private OrderId id;
    private UserId userId;
    private IdempotencyKey idempotencyKey;
    private OrderStatus status;
    private Money totalAmount;
    private ShippingAddress shippingAddress;
    private AddressId addressId;
    private RecipientName recipientName;
    private RecipientPhone recipientPhone;
    private String notes;
    private List<OrderItem> items;
    private Long version;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    private LocalDateTime completedAt;
    private LocalDateTime deliveredAt;
    private String failureReason;
    private ReservationId reservationId;
    private VoucherCode voucherCode;

    private Order() {
        this.items = new ArrayList<>();
    }

    // -----------------------------------------------------------------------
    // Factory: create new order
    // -----------------------------------------------------------------------
    public static Order create(UserId userId, IdempotencyKey idempotencyKey,
                               ShippingAddress shippingAddress, AddressId addressId,
                               RecipientName recipientName, RecipientPhone recipientPhone,
                               String notes) {
        Order order = new Order();
        order.userId = userId;
        order.idempotencyKey = idempotencyKey;
        order.status = OrderStatus.PENDING;
        order.totalAmount = Money.zero();
        order.shippingAddress = shippingAddress;
        order.addressId = addressId;
        order.recipientName = recipientName;
        order.recipientPhone = recipientPhone;
        order.notes = notes;
        order.createdAt = LocalDateTime.now();
        order.updatedAt = LocalDateTime.now();
        return order;
    }

    // -----------------------------------------------------------------------
    // Factory: reconstitute from persistence
    // -----------------------------------------------------------------------
    public static Order reconstitute(OrderId id, UserId userId, IdempotencyKey idempotencyKey,
                                     OrderStatus status, Money totalAmount,
                                     ShippingAddress shippingAddress, AddressId addressId,
                                     RecipientName recipientName, RecipientPhone recipientPhone,
                                     String notes, List<OrderItem> items, Long version,
                                     LocalDateTime createdAt, LocalDateTime updatedAt,
                                     LocalDateTime completedAt, LocalDateTime deliveredAt,
                                     String failureReason, ReservationId reservationId,
                                     VoucherCode voucherCode) {
        Order order = new Order();
        order.id = id;
        order.userId = userId;
        order.idempotencyKey = idempotencyKey;
        order.status = status;
        order.totalAmount = totalAmount;
        order.shippingAddress = shippingAddress;
        order.addressId = addressId;
        order.recipientName = recipientName;
        order.recipientPhone = recipientPhone;
        order.notes = notes;
        order.items = items != null ? new ArrayList<>(items) : new ArrayList<>();
        order.version = version;
        order.createdAt = createdAt;
        order.updatedAt = updatedAt;
        order.completedAt = completedAt;
        order.deliveredAt = deliveredAt;
        order.failureReason = failureReason;
        order.reservationId = reservationId;
        order.voucherCode = voucherCode;
        return order;
    }

    // -----------------------------------------------------------------------
    // Convenience: set id after persistence (infrastructure layer only)
    // -----------------------------------------------------------------------
    public void setId(OrderId id) {
        if (this.id != null) {
            throw new IllegalStateException("Order ID is already set");
        }
        this.id = id;
    }

    // -----------------------------------------------------------------------
    // Convenience accessors for raw primitives (used by infrastructure/DTO)
    // -----------------------------------------------------------------------
    public Long getIdValue() {
        return id != null ? id.getValue() : null;
    }

    public Long getUserIdValue() {
        return userId != null ? userId.getValue() : null;
    }

    // -----------------------------------------------------------------------
    // Business methods
    // -----------------------------------------------------------------------
    public void addItem(OrderItem item) {
        items.add(item);
        recalculateTotal();
        this.updatedAt = LocalDateTime.now();
    }

    public void removeItem(OrderItem item) {
        items.remove(item);
        recalculateTotal();
        this.updatedAt = LocalDateTime.now();
    }

    private void recalculateTotal() {
        Money sum = Money.zero();
        for (OrderItem item : items) {
            sum = sum.add(item.getSubtotal());
        }
        this.totalAmount = sum;
    }

    public void markInventoryReserved() {
        if (this.status != OrderStatus.PENDING) {
            throw new IllegalStateException(
                    "Cannot transition from " + status + " to INVENTORY_RESERVED");
        }
        this.status = OrderStatus.INVENTORY_RESERVED;
        this.updatedAt = LocalDateTime.now();
    }

    public void markPaymentPending() {
        if (this.status != OrderStatus.INVENTORY_RESERVED) {
            throw new IllegalStateException(
                    "Cannot transition from " + status + " to PAYMENT_PENDING");
        }
        this.status = OrderStatus.PAYMENT_PENDING;
        this.updatedAt = LocalDateTime.now();
    }

    public void markPaymentCompleted() {
        if (this.status != OrderStatus.PAYMENT_PENDING) {
            throw new IllegalStateException(
                    "Cannot transition from " + status + " to PAYMENT_COMPLETED");
        }
        this.status = OrderStatus.PAYMENT_COMPLETED;
        this.updatedAt = LocalDateTime.now();
    }

    public void markConfirmed() {
        if (this.status != OrderStatus.PAYMENT_COMPLETED) {
            throw new IllegalStateException(
                    "Cannot transition from " + status + " to CONFIRMED");
        }
        this.status = OrderStatus.CONFIRMED;
        this.completedAt = LocalDateTime.now();
        this.updatedAt = LocalDateTime.now();
    }

    public void markShipped() {
        if (this.status != OrderStatus.CONFIRMED) {
            throw new IllegalStateException(
                    "Cannot transition from " + status + " to SHIPPED");
        }
        this.status = OrderStatus.SHIPPED;
        this.updatedAt = LocalDateTime.now();
    }

    public void markDelivered() {
        if (this.status != OrderStatus.SHIPPED) {
            throw new IllegalStateException(
                    "Cannot transition from " + status + " to DELIVERED");
        }
        this.status = OrderStatus.DELIVERED;
        this.deliveredAt = LocalDateTime.now();
        this.updatedAt = LocalDateTime.now();
    }

    public void markCancelled(String reason) {
        if (!canBeCancelled()) {
            throw new IllegalStateException(
                    "Cannot transition from " + status + " to CANCELLED");
        }
        this.status = OrderStatus.CANCELLED;
        this.failureReason = reason;
        this.updatedAt = LocalDateTime.now();
    }

    public void markFailed(String reason) {
        this.status = OrderStatus.FAILED;
        this.failureReason = reason;
        this.updatedAt = LocalDateTime.now();
    }

    public boolean canBeCancelled() {
        return status == OrderStatus.PENDING
                || status == OrderStatus.INVENTORY_RESERVED
                || status == OrderStatus.PAYMENT_PENDING;
    }

    public void assignReservation(ReservationId reservationId) {
        this.reservationId = reservationId;
        this.updatedAt = LocalDateTime.now();
    }

    public List<OrderItem> getItems() {
        return Collections.unmodifiableList(items);
    }
}
