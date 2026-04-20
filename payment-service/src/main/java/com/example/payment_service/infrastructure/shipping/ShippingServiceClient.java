package com.example.payment_service.infrastructure.shipping;

import com.example.payment_service.infrastructure.order.OrderServiceClient.OrderSnapshot;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.web.client.RestTemplateBuilder;
import org.springframework.http.*;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestTemplate;

import java.time.Duration;
import java.util.HashMap;
import java.util.Map;

/**
 * Client gọi shipping-service để tạo shipment sau khi payment PAID.
 * Best-effort: nếu shipping-service unavailable thì chỉ log, KHÔNG rollback payment
 * (vì tiền đã trừ, admin có thể tạo shipment thủ công sau).
 */
@Component
@Slf4j
public class ShippingServiceClient {

    private final RestTemplate restTemplate;
    private final String shippingServiceUrl;

    public ShippingServiceClient(
            RestTemplateBuilder builder,
            @Value("${services.shipping-url:http://localhost:8092}") String shippingServiceUrl) {
        this.restTemplate = builder
                .setConnectTimeout(Duration.ofSeconds(3))
                .setReadTimeout(Duration.ofSeconds(5))
                .build();
        this.shippingServiceUrl = shippingServiceUrl;
    }

    /**
     * Tạo shipment từ order snapshot — recipient info lấy từ address user đã chọn lúc đặt.
     * Fallback cho guest/legacy orders: dùng placeholder khi snapshot fields thiếu.
     *
     * @return shipmentId nếu tạo thành công, null nếu fail
     */
    public Long createShipmentFromSnapshot(String orderId, Long userId, OrderSnapshot snap, String authToken) {
        try {
            Map<String, Object> body = new HashMap<>();
            body.put("orderId", orderId);
            body.put("userId", userId);
            body.put("recipientName", orDefault(snap.recipientName(), "Customer " + userId));
            // Fallback số hợp lệ theo regex VN của shipping-service (tránh validation fail).
            body.put("recipientPhone", orDefault(snap.recipientPhone(), "0901234567"));
            body.put("addressLine", orDefault(snap.shippingAddress(), "Unknown address"));
            body.put("ward", orDefault(snap.ward(), ""));
            body.put("district", orDefault(snap.district(), "Unknown"));
            body.put("city", orDefault(snap.city(), "HCMC"));
            if (snap.country() != null) body.put("country", snap.country());
            if (snap.postalCode() != null) body.put("postalCode", snap.postalCode());

            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            if (authToken != null) {
                headers.setBearerAuth(authToken);
            }

            String url = shippingServiceUrl + "/api/shipments/internal";
            @SuppressWarnings("rawtypes")
            ResponseEntity<Map> resp = restTemplate.exchange(
                    url, HttpMethod.POST, new HttpEntity<>(body, headers), Map.class);

            if (resp.getStatusCode().is2xxSuccessful() && resp.getBody() != null) {
                Object id = resp.getBody().get("id");
                log.info("Created shipment {} for order {} (recipient={})", id, orderId, snap.recipientName());
                return id != null ? ((Number) id).longValue() : null;
            }
            return null;
        } catch (RestClientException e) {
            log.warn("Failed to create shipment for order {}: {}", orderId, e.getMessage());
            return null;
        }
    }

    /**
     * Legacy overload — giữ để tương thích với caller cũ chỉ có address string.
     * Wraps vào OrderSnapshot rỗng với chỉ shippingAddress.
     */
    public Long createShipmentForOrder(String orderId, Long userId, String shippingAddress, String authToken) {
        OrderSnapshot legacy = new OrderSnapshot(shippingAddress, null, null, null, null, null, null, null);
        return createShipmentFromSnapshot(orderId, userId, legacy, authToken);
    }

    private static String orDefault(String v, String fallback) {
        return (v == null || v.isBlank()) ? fallback : v;
    }
}
