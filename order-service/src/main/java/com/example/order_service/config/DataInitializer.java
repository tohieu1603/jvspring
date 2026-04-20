package com.example.order_service.config;

import com.example.order_service.domain.model.order.Order;
import com.example.order_service.domain.model.order.OrderItem;
import com.example.order_service.domain.model.order.OrderStatus;
import com.example.order_service.domain.model.order.valueobject.IdempotencyKey;
import com.example.order_service.domain.model.order.valueobject.Money;
import com.example.order_service.domain.model.order.valueobject.ProductId;
import com.example.order_service.domain.model.order.valueobject.ProductName;
import com.example.order_service.domain.model.order.valueobject.Quantity;
import com.example.order_service.domain.model.order.valueobject.ShippingAddress;
import com.example.order_service.domain.model.order.valueobject.UserId;
import com.example.order_service.domain.repository.OrderRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

@Component
@org.springframework.core.annotation.Order(1)
@RequiredArgsConstructor
@Slf4j
public class DataInitializer implements CommandLineRunner {

    private final OrderRepository orderRepo;

    @Override
    public void run(String... args) {
        var existing = orderRepo.findByUserId(3L, PageRequest.of(0, 1));
        if (existing.getTotalElements() > 0) {
            log.info("[OrderData] Data already exists, skipping initialization.");
            return;
        }
        log.info("[OrderData] Initializing order sample data...");

        Order order1 = buildOrder(3L, "ord-" + UUID.randomUUID().toString().substring(0, 8),
                OrderStatus.DELIVERED, "25 Bạch Đằng", "Thạch Thang", "Hải Châu", "Đà Nẵng",
                "Giao hàng nhanh giúp mình nhé.",
                LocalDateTime.now().minusDays(15), LocalDateTime.now().minusDays(10));
        addItem(order1, 1L,  "iPhone 15 Pro Max 256GB Đen", new BigDecimal("31990000"), 1);
        addItem(order1, 40L, "Apple AirPods Pro Gen 2",      new BigDecimal("6290000"),  1);
        orderRepo.save(order1);

        Order order2 = buildOrder(3L, "ord-" + UUID.randomUUID().toString().substring(0, 8),
                OrderStatus.CONFIRMED, "25 Bạch Đằng", "Thạch Thang", "Hải Châu", "Đà Nẵng", null,
                LocalDateTime.now().minusDays(3), null);
        addItem(order2, 4L, "Samsung Galaxy S24 Ultra 256GB Đen", new BigDecimal("28990000"), 1);
        orderRepo.save(order2);

        Order order3 = buildOrder(4L, "ord-" + UUID.randomUUID().toString().substring(0, 8),
                OrderStatus.SHIPPED, "12 Trần Phú", "Vĩnh Ninh", "Thành phố Huế", "Thừa Thiên Huế",
                "Đóng gói kỹ giúp em với ạ.",
                LocalDateTime.now().minusDays(5), null);
        addItem(order3, 10L, "MacBook Pro M3 14\" 16GB/512GB", new BigDecimal("45990000"), 1);
        addItem(order3, 43L, "Anker PowerCore 20000mAh Đen",   new BigDecimal("849000"),   1);
        orderRepo.save(order3);

        Order order4 = buildOrder(5L, "ord-" + UUID.randomUUID().toString().substring(0, 8),
                OrderStatus.PENDING, "67 Lê Văn Lương", "Nhân Chính", "Thanh Xuân", "Hà Nội", null,
                LocalDateTime.now().minusHours(2), null);
        addItem(order4, 17L, "Áo Thun Uniqlo AIRism Đen Size S", new BigDecimal("249000"),  3);
        addItem(order4, 22L, "Quần Jean Levi's 501 Xanh Size 32", new BigDecimal("1390000"), 1);
        orderRepo.save(order4);

        Order order5 = buildOrder(6L, "ord-" + UUID.randomUUID().toString().substring(0, 8),
                OrderStatus.CANCELLED, "33 Hùng Vương", "An Hải Bắc", "Sơn Trà", "Đà Nẵng", null,
                LocalDateTime.now().minusDays(7), null);
        addItem(order5, 29L, "Nike Air Max 90 Trắng Size 40", new BigDecimal("2890000"), 1);
        orderRepo.save(order5);

        Order order6 = buildOrder(7L, "ord-" + UUID.randomUUID().toString().substring(0, 8),
                OrderStatus.DELIVERED, "55 Võ Thị Sáu", "Phường 6", "Quận 3", "Hồ Chí Minh",
                "Giao buổi sáng nhé shop.",
                LocalDateTime.now().minusDays(20), LocalDateTime.now().minusDays(17));
        addItem(order6, 45L, "Nồi Chiên Không Dầu Philips 7.3L", new BigDecimal("2990000"), 1);
        addItem(order6, 46L, "Robot Hút Bụi Xiaomi X20 Plus",     new BigDecimal("8490000"), 1);
        orderRepo.save(order6);

        Order order7 = buildOrder(8L, "ord-" + UUID.randomUUID().toString().substring(0, 8),
                OrderStatus.PAYMENT_PENDING, "89 Đinh Tiên Hoàng", "Đa Kao", "Quận 1", "Hồ Chí Minh", null,
                LocalDateTime.now().minusMinutes(30), null);
        addItem(order7, 41L, "Samsung Galaxy Watch 6 Classic Đen", new BigDecimal("7990000"), 1);
        addItem(order7, 47L, "Son MAC Retro Matte Ruby Woo",        new BigDecimal("650000"),  2);
        orderRepo.save(order7);

        Order order8 = buildOrder(4L, "ord-" + UUID.randomUUID().toString().substring(0, 8),
                OrderStatus.CONFIRMED, "12 Trần Phú", "Vĩnh Ninh", "Thành phố Huế", "Thừa Thiên Huế",
                "Hộp giày đừng bị móp nhé.",
                LocalDateTime.now().minusDays(2), null);
        addItem(order8, 33L, "Adidas Ultraboost 23 Trắng Size 41", new BigDecimal("3490000"), 1);
        addItem(order8, 37L, "Converse Chuck Taylor Trắng Size 40", new BigDecimal("1190000"), 1);
        orderRepo.save(order8);

        Order order9 = buildOrder(5L, "ord-" + UUID.randomUUID().toString().substring(0, 8),
                OrderStatus.DELIVERED, "67 Lê Văn Lương", "Nhân Chính", "Thanh Xuân", "Hà Nội", null,
                LocalDateTime.now().minusDays(25), LocalDateTime.now().minusDays(22));
        addItem(order9, 49L, "Kem Chống Nắng Anessa SPF50+ 60ml",   new BigDecimal("469000"),  2);
        addItem(order9, 25L, "Áo Khoác Nike Tech Fleece Đen Size M", new BigDecimal("2590000"), 1);
        orderRepo.save(order9);

        Order order10 = buildOrder(6L, "ord-" + UUID.randomUUID().toString().substring(0, 8),
                OrderStatus.FAILED, "33 Hùng Vương", "An Hải Bắc", "Sơn Trà", "Đà Nẵng", null,
                LocalDateTime.now().minusDays(1), null);
        order10.markFailed("Thanh toán thất bại - ngân hàng từ chối giao dịch");
        addItem(order10, 13L, "Dell XPS 15 OLED 32GB/1TB", new BigDecimal("48990000"), 1);
        orderRepo.save(order10);

        log.info("[OrderData] Sample orders initialized.");
    }

    private Order buildOrder(Long userId, String idempotencyKey, OrderStatus status,
                              String street, String ward, String district, String city,
                              String notes, LocalDateTime createdAt, LocalDateTime completedAt) {
        ShippingAddress shippingAddress = ShippingAddress.of(street, ward, district, city, "Vietnam", null);
        Order order = Order.reconstitute(
                null,
                UserId.of(userId),
                IdempotencyKey.of(idempotencyKey),
                status,
                Money.zero(),
                shippingAddress,
                null, null, null,
                notes,
                null,
                null,
                createdAt,
                createdAt,
                completedAt,
                null, null, null, null
        );
        return order;
    }

    private void addItem(Order order, Long productId, String productName,
                          BigDecimal unitPrice, int quantity) {
        order.addItem(OrderItem.create(
                ProductId.of(productId),
                ProductName.of(productName),
                Money.of(unitPrice),
                Quantity.of(quantity)
        ));
    }
}
