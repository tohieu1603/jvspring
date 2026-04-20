package com.example.payment_service.infrastructure.order;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.web.client.RestTemplateBuilder;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestTemplate;

import java.time.Duration;
import java.util.Map;
import java.util.Optional;

/**
 * Client gọi order-service để lấy địa chỉ snapshot + recipient info của đơn hàng.
 * Dùng trong flow payment PAID → auto-create shipment với đúng địa chỉ user đã chọn lúc đặt.
 */
@Component
@Slf4j
public class OrderServiceClient {

    private final RestTemplate restTemplate;
    private final String orderServiceUrl;

    public OrderServiceClient(
            RestTemplateBuilder builder,
            @Value("${services.order-url:http://localhost:8086}") String orderServiceUrl) {
        this.restTemplate = builder
                .connectTimeout(Duration.ofSeconds(3))
                .readTimeout(Duration.ofSeconds(5))
                .build();
        this.orderServiceUrl = orderServiceUrl;
    }

    /** Legacy — chỉ lấy địa chỉ render full string. Giữ để không break callers cũ. */
    public Optional<String> getShippingAddress(String orderId) {
        return getOrderSnapshot(orderId).map(OrderSnapshot::shippingAddress);
    }

    /**
     * Lấy full snapshot của order (địa chỉ + recipient) để payment truyền sang shipping-service.
     * Trả empty nếu order không tồn tại hoặc service down → caller fallback hoặc skip shipment.
     */
    @SuppressWarnings("unchecked")
    public Optional<OrderSnapshot> getOrderSnapshot(String orderId) {
        try {
            String url = orderServiceUrl + "/api/orders/" + orderId + "/internal";
            Map<String, Object> body = restTemplate.getForObject(url, Map.class);
            if (body == null) return Optional.empty();
            return Optional.of(new OrderSnapshot(
                    asString(body.get("shippingAddress")),
                    asString(body.get("recipientName")),
                    asString(body.get("recipientPhone")),
                    asString(body.get("ward")),
                    asString(body.get("district")),
                    asString(body.get("city")),
                    asString(body.get("country")),
                    asString(body.get("postalCode"))
            ));
        } catch (Exception e) {
            log.warn("Could not fetch order {} snapshot: {}", orderId, e.getMessage());
            return Optional.empty();
        }
    }

    private static String asString(Object v) { return v != null ? v.toString() : null; }

    /** Immutable snapshot mang thông tin đủ để tạo shipment. */
    public record OrderSnapshot(
            String shippingAddress,
            String recipientName,
            String recipientPhone,
            String ward,
            String district,
            String city,
            String country,
            String postalCode) {}
}
