package com.example.payment_service.infrastructure.momo;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.util.UriComponentsBuilder;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.UUID;

/**
 * Tạo URL thanh toán MoMo (dạng placeholder/sandbox).
 * <p>
 * Trong production, endpoint chuẩn là:
 *   POST https://payment.momo.vn/v2/gateway/api/create (JSON + HMAC signature)
 * Để giữ demo đơn giản, service này tạo link redirect tĩnh với các tham số cơ bản
 * và 1 hash để phía client có thể xác minh. Production cần thay bằng HTTP call thật
 * đến MoMo API.
 */
@Service
public class MomoPayUrlService {

    @Value("${momo.partner-code:MOMO_DEMO}")
    private String partnerCode;

    @Value("${momo.sandbox-base-url:https://test-payment.momo.vn/v2/gateway/pay}")
    private String sandboxBaseUrl;

    @Value("${momo.return-url:http://localhost:3000/payment/momo/return}")
    private String returnUrl;

    /**
     * Tạo URL thanh toán MoMo cho đơn hàng.
     * @param orderId mã đơn hàng
     * @param amount  số tiền VND
     * @return URL redirect người dùng sang MoMo wallet
     */
    public String generatePayUrl(String orderId, BigDecimal amount) {
        String requestId = UUID.randomUUID().toString();
        String sig = sign(orderId + amount.longValue() + requestId);

        return UriComponentsBuilder.fromHttpUrl(sandboxBaseUrl)
                .queryParam("partnerCode", partnerCode)
                .queryParam("orderId", orderId)
                .queryParam("requestId", requestId)
                .queryParam("amount", amount.longValue())
                .queryParam("returnUrl", returnUrl)
                .queryParam("sig", sig)
                .build()
                .toUriString();
    }

    /** SHA-256 hash (demo). Production: HMAC-SHA256 với secret key của MoMo. */
    private String sign(String data) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] hash = md.digest(data.getBytes(StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder();
            for (byte b : hash) sb.append(String.format("%02x", b));
            return sb.substring(0, 16); // short hash for URL brevity
        } catch (Exception e) {
            return "invalid";
        }
    }

    public String getPartnerCode() { return partnerCode; }
}
