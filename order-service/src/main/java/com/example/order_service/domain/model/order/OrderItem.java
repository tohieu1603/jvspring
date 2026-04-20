package com.example.order_service.domain.model.order;

import com.example.order_service.domain.model.order.valueobject.Money;
import com.example.order_service.domain.model.order.valueobject.OrderItemId;
import com.example.order_service.domain.model.order.valueobject.ProductId;
import com.example.order_service.domain.model.order.valueobject.ProductName;
import com.example.order_service.domain.model.order.valueobject.Quantity;
import lombok.Getter;

@Getter
public class OrderItem {

    private OrderItemId id;
    private ProductId productId;
    private ProductName productName;
    private Money unitPrice;
    private Quantity quantity;

    private OrderItem() {}

    public static OrderItem create(ProductId productId, ProductName productName,
                                   Money unitPrice, Quantity quantity) {
        OrderItem item = new OrderItem();
        item.productId = productId;
        item.productName = productName;
        item.unitPrice = unitPrice;
        item.quantity = quantity;
        return item;
    }

    public static OrderItem reconstitute(OrderItemId id, ProductId productId,
                                         ProductName productName, Money unitPrice,
                                         Quantity quantity) {
        OrderItem item = new OrderItem();
        item.id = id;
        item.productId = productId;
        item.productName = productName;
        item.unitPrice = unitPrice;
        item.quantity = quantity;
        return item;
    }

    public Money getSubtotal() {
        return quantity.multiply(unitPrice);
    }
}
