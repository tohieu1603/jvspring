package com.example.order_service.infrastructure.client;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.web.client.RestTemplateBuilder;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestTemplate;

import java.time.Duration;
import java.util.Map;
import java.util.Optional;

/**
 * Client để order-service resolve address từ user-profile-service khi tạo đơn.
 *
 * Flow:
 *   Client truyền addressId → order-service GET /api/profiles/internal/addresses/{id}?userId=X
 *   → snapshot các field vào Order entity (Option A — immutable snapshot).
 *
 * Gọi internal endpoint (không cần JWT). Trả Optional.empty() nếu address không tồn tại
 * hoặc không thuộc user; caller quyết định fail hay fallback về shippingAddress string.
 */
@Component
@Slf4j
public class UserProfileServiceClient {

    private final RestTemplate restTemplate;
    private final String userProfileUrl;

    public UserProfileServiceClient(
            RestTemplateBuilder builder,
            @Value("${services.user-profile-url:http://localhost:8087}") String userProfileUrl) {
        this.restTemplate = builder
                .setConnectTimeout(Duration.ofSeconds(3))
                .setReadTimeout(Duration.ofSeconds(5))
                .build();
        this.userProfileUrl = userProfileUrl;
    }

    public Optional<AddressSnapshot> getAddress(Long userId, Long addressId) {
        try {
            String url = userProfileUrl + "/api/profiles/internal/addresses/" + addressId
                    + "?userId=" + userId;
            @SuppressWarnings("unchecked")
            Map<String, Object> body = restTemplate.getForObject(url, Map.class);
            if (body == null) return Optional.empty();

            // Controller trả ResponseEntity<AddressDTO> trực tiếp (không wrap ApiResponse)
            // nên parse thẳng các field.
            return Optional.of(new AddressSnapshot(
                    asLong(body.get("id")),
                    asString(body.get("recipientName")),
                    asString(body.get("phone")),
                    asString(body.get("street")),
                    asString(body.get("ward")),
                    asString(body.get("district")),
                    asString(body.get("city")),
                    asString(body.get("country")),
                    asString(body.get("postalCode"))
            ));
        } catch (HttpClientErrorException e) {
            if (e.getStatusCode() == HttpStatus.NOT_FOUND) {
                log.warn("Address {} not found for user {}", addressId, userId);
                return Optional.empty();
            }
            log.error("User-profile-service error: {}", e.getMessage());
            return Optional.empty();
        } catch (RestClientException e) {
            log.warn("User-profile-service unavailable: {}", e.getMessage());
            return Optional.empty();
        }
    }

    private static String asString(Object v) { return v != null ? v.toString() : null; }
    private static Long asLong(Object v) { return v instanceof Number n ? n.longValue() : null; }

    /**
     * Snapshot record — chỉ mang các field order-service cần chụp vào Order entity.
     * Không phụ thuộc DTO của user-profile-service (inter-service boundary).
     */
    public record AddressSnapshot(
            Long id,
            String recipientName,
            String phone,
            String street,
            String ward,
            String district,
            String city,
            String country,
            String postalCode) {

        /** Render thành 1 dòng human-readable để lưu vào shipping_address của Order. */
        public String toFullLine() {
            StringBuilder sb = new StringBuilder();
            if (street != null && !street.isBlank()) sb.append(street);
            appendPart(sb, ward);
            appendPart(sb, district);
            appendPart(sb, city);
            appendPart(sb, country);
            return sb.toString();
        }

        private static void appendPart(StringBuilder sb, String part) {
            if (part == null || part.isBlank()) return;
            if (sb.length() > 0) sb.append(", ");
            sb.append(part);
        }
    }
}
