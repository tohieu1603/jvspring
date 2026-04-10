package com.example.order_service.config;

import com.example.order_service.domain.OrderItem;
import com.example.order_service.domain.OrderStatus;
import com.example.order_service.infrastructure.persistence.OrderRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

@Component
@Order(1)
@RequiredArgsConstructor
@Slf4j
public class DataInitializer implements CommandLineRunner {

    private final OrderRepository orderRepo;

    @Override
    public void run(String... args) {
        if (orderRepo.count() > 0) {
            log.info("[OrderData] Data already exists, skipping initialization.");
            return;
        }
        log.info("[OrderData] Initializing order sample data...");

        // Đơn 1 — userId=3, DELIVERED (iPhone 15 Pro Max + AirPods Pro)
        com.example.order_service.domain.Order order1 = buildOrder(
            3L, "ord-" + UUID.randomUUID().toString().substring(0, 8),
            OrderStatus.DELIVERED,
            "25 Bạch Đằng, Thạch Thang, Hải Châu, Đà Nẵng",
            "Giao hàng nhanh giúp mình nhé.",
            LocalDateTime.now().minusDays(15),
            LocalDateTime.now().minusDays(10)
        );
        addItem(order1, 1L,  "iPhone 15 Pro Max 256GB Đen",        new BigDecimal("31990000"), 1);
        addItem(order1, 40L, "Apple AirPods Pro Gen 2",             new BigDecimal("6290000"),  1);
        orderRepo.save(order1);

        // Đơn 2 — userId=3, CONFIRMED (Samsung S24 Ultra)
        com.example.order_service.domain.Order order2 = buildOrder(
            3L, "ord-" + UUID.randomUUID().toString().substring(0, 8),
            OrderStatus.CONFIRMED,
            "25 Bạch Đằng, Thạch Thang, Hải Châu, Đà Nẵng",
            null,
            LocalDateTime.now().minusDays(3),
            null
        );
        addItem(order2, 4L, "Samsung Galaxy S24 Ultra 256GB Đen", new BigDecimal("28990000"), 1);
        orderRepo.save(order2);

        // Đơn 3 — userId=4, SHIPPED (MacBook Pro M3 + Anker PowerBank)
        com.example.order_service.domain.Order order3 = buildOrder(
            4L, "ord-" + UUID.randomUUID().toString().substring(0, 8),
            OrderStatus.SHIPPED,
            "12 Trần Phú, Vĩnh Ninh, Thành phố Huế, Thừa Thiên Huế",
            "Đóng gói kỹ giúp em với ạ.",
            LocalDateTime.now().minusDays(5),
            null
        );
        addItem(order3, 10L, "MacBook Pro M3 14\" 16GB/512GB", new BigDecimal("45990000"), 1);
        addItem(order3, 43L, "Anker PowerCore 20000mAh Đen",   new BigDecimal("849000"),  1);
        orderRepo.save(order3);

        // Đơn 4 — userId=5, PENDING (Áo thun Uniqlo x3 + Quần jean Levi's)
        com.example.order_service.domain.Order order4 = buildOrder(
            5L, "ord-" + UUID.randomUUID().toString().substring(0, 8),
            OrderStatus.PENDING,
            "67 Lê Văn Lương, Nhân Chính, Thanh Xuân, Hà Nội",
            null,
            LocalDateTime.now().minusHours(2),
            null
        );
        addItem(order4, 17L, "Áo Thun Uniqlo AIRism Đen Size S",      new BigDecimal("249000"),  3);
        addItem(order4, 22L, "Quần Jean Levi's 501 Xanh Size 32",      new BigDecimal("1390000"), 1);
        orderRepo.save(order4);

        // Đơn 5 — userId=6, CANCELLED (Nike Air Max 90)
        com.example.order_service.domain.Order order5 = buildOrder(
            6L, "ord-" + UUID.randomUUID().toString().substring(0, 8),
            OrderStatus.CANCELLED,
            "33 Hùng Vương, An Hải Bắc, Sơn Trà, Đà Nẵng",
            null,
            LocalDateTime.now().minusDays(7),
            null
        );
        addItem(order5, 29L, "Nike Air Max 90 Trắng Size 40", new BigDecimal("2890000"), 1);
        orderRepo.save(order5);

        // Đơn 6 — userId=7, DELIVERED (Nồi chiên Philips + Robot Xiaomi)
        com.example.order_service.domain.Order order6 = buildOrder(
            7L, "ord-" + UUID.randomUUID().toString().substring(0, 8),
            OrderStatus.DELIVERED,
            "55 Võ Thị Sáu, Phường 6, Quận 3, Hồ Chí Minh",
            "Giao buổi sáng nhé shop.",
            LocalDateTime.now().minusDays(20),
            LocalDateTime.now().minusDays(17)
        );
        addItem(order6, 45L, "Nồi Chiên Không Dầu Philips 7.3L", new BigDecimal("2990000"), 1);
        addItem(order6, 46L, "Robot Hút Bụi Xiaomi X20 Plus",     new BigDecimal("8490000"), 1);
        orderRepo.save(order6);

        // Đơn 7 — userId=8, PAYMENT_PENDING (Samsung Galaxy Watch + Son MAC)
        com.example.order_service.domain.Order order7 = buildOrder(
            8L, "ord-" + UUID.randomUUID().toString().substring(0, 8),
            OrderStatus.PAYMENT_PENDING,
            "89 Đinh Tiên Hoàng, Đa Kao, Quận 1, Hồ Chí Minh",
            null,
            LocalDateTime.now().minusMinutes(30),
            null
        );
        addItem(order7, 41L, "Samsung Galaxy Watch 6 Classic Đen",  new BigDecimal("7990000"), 1);
        addItem(order7, 47L, "Son MAC Retro Matte Ruby Woo",         new BigDecimal("650000"),  2);
        orderRepo.save(order7);

        // Đơn 8 — userId=4, CONFIRMED (Adidas Ultraboost + Converse)
        com.example.order_service.domain.Order order8 = buildOrder(
            4L, "ord-" + UUID.randomUUID().toString().substring(0, 8),
            OrderStatus.CONFIRMED,
            "12 Trần Phú, Vĩnh Ninh, Thành phố Huế, Thừa Thiên Huế",
            "Hộp giày đừng bị móp nhé.",
            LocalDateTime.now().minusDays(2),
            null
        );
        addItem(order8, 33L, "Adidas Ultraboost 23 Trắng Size 41",    new BigDecimal("3490000"), 1);
        addItem(order8, 37L, "Converse Chuck Taylor Trắng Size 40",    new BigDecimal("1190000"), 1);
        orderRepo.save(order8);

        // Đơn 9 — userId=5, DELIVERED (Kem chống nắng Anessa x2 + Áo khoác Nike)
        com.example.order_service.domain.Order order9 = buildOrder(
            5L, "ord-" + UUID.randomUUID().toString().substring(0, 8),
            OrderStatus.DELIVERED,
            "67 Lê Văn Lương, Nhân Chính, Thanh Xuân, Hà Nội",
            null,
            LocalDateTime.now().minusDays(25),
            LocalDateTime.now().minusDays(22)
        );
        addItem(order9, 49L, "Kem Chống Nắng Anessa SPF50+ 60ml",  new BigDecimal("469000"),  2);
        addItem(order9, 25L, "Áo Khoác Nike Tech Fleece Đen Size M", new BigDecimal("2590000"), 1);
        orderRepo.save(order9);

        // Đơn 10 — userId=6, FAILED (Dell XPS 15)
        com.example.order_service.domain.Order order10 = buildOrder(
            6L, "ord-" + UUID.randomUUID().toString().substring(0, 8),
            OrderStatus.FAILED,
            "33 Hùng Vương, An Hải Bắc, Sơn Trà, Đà Nẵng",
            null,
            LocalDateTime.now().minusDays(1),
            null
        );
        order10.markFailed("Thanh toán thất bại - ngân hàng từ chối giao dịch");
        addItem(order10, 13L, "Dell XPS 15 OLED 32GB/1TB", new BigDecimal("48990000"), 1);
        orderRepo.save(order10);

        log.info("[OrderData] Initialized {} orders.", orderRepo.count());
    }

    private com.example.order_service.domain.Order buildOrder(
            Long userId, String idempotencyKey, OrderStatus status,
            String shippingAddress, String notes,
            LocalDateTime createdAt, LocalDateTime completedAt) {

        com.example.order_service.domain.Order o = com.example.order_service.domain.Order.builder()
                .userId(userId)
                .idempotencyKey(idempotencyKey)
                .status(status)
                .totalAmount(BigDecimal.ZERO) // recalculated when items added
                .shippingAddress(shippingAddress)
                .notes(notes)
                .createdAt(createdAt)
                .updatedAt(createdAt)
                .completedAt(completedAt)
                .build();
        return o;
    }

    private void addItem(com.example.order_service.domain.Order order,
                          Long productId, String productName,
                          BigDecimal unitPrice, int quantity) {
        OrderItem item = OrderItem.builder()
                .productId(productId)
                .productName(productName)
                .unitPrice(unitPrice)
                .quantity(quantity)
                .build();
        order.addItem(item);
    }
}
