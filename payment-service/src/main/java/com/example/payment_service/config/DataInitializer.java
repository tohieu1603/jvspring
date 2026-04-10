package com.example.payment_service.config;

import com.example.payment_service.infrastructure.persistence.PaymentJpaEntity;
import com.example.payment_service.infrastructure.persistence.PaymentJpaRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.UUID;

@Component
@Order(1)
@RequiredArgsConstructor
@Slf4j
public class DataInitializer implements CommandLineRunner {

    private final PaymentJpaRepository paymentRepo;

    @Override
    public void run(String... args) {
        if (paymentRepo.count() > 0) {
            log.info("[PaymentData] Data already exists, skipping initialization.");
            return;
        }
        log.info("[PaymentData] Initializing payment sample data...");

        Instant now = Instant.now();

        // Đơn 1 (userId=3, DELIVERED) → PAID qua BANK_TRANSFER
        save("1", 3L, new BigDecimal("38280000"), "VND", "BANK_TRANSFER", "PAID",
             "TXN-" + uuid(), now.minus(10, ChronoUnit.DAYS),
             "{\"bank\":\"Vietcombank\",\"reference\":\"VCB20240308001\"}",
             null);

        // Đơn 2 (userId=3, CONFIRMED) → PAID qua MOMO
        save("2", 3L, new BigDecimal("28990000"), "VND", "MOMO", "PAID",
             "TXN-" + uuid(), now.minus(3, ChronoUnit.DAYS),
             "{\"momoTransId\":\"MM20240315002\",\"payUrl\":null}",
             null);

        // Đơn 3 (userId=4, SHIPPED) → PAID qua VNPAY
        save("3", 4L, new BigDecimal("46839000"), "VND", "VNPAY", "PAID",
             "TXN-" + uuid(), now.minus(5, ChronoUnit.DAYS),
             "{\"vnpayTransactionNo\":\"VP20240310003\",\"bankCode\":\"NCB\"}",
             null);

        // Đơn 4 (userId=5, PENDING) → PENDING (chưa thanh toán)
        save("4", 5L, new BigDecimal("2137000"), "VND", "BANK_TRANSFER", "PENDING",
             null, null,
             null,
             "Khách hàng đang chờ thanh toán chuyển khoản.");

        // Đơn 5 (userId=6, CANCELLED) → REFUNDED
        save("5", 6L, new BigDecimal("2890000"), "VND", "VNPAY", "REFUNDED",
             "TXN-" + uuid(), now.minus(7, ChronoUnit.DAYS),
             "{\"vnpayTransactionNo\":\"VP20240308005\",\"bankCode\":\"VCB\"}",
             "Hoàn tiền do đơn hàng bị hủy.");

        // Đơn 6 (userId=7, DELIVERED) → PAID qua COD
        save("6", 7L, new BigDecimal("11480000"), "VND", "COD", "PAID",
             "TXN-" + uuid(), now.minus(17, ChronoUnit.DAYS),
             "{\"collectedBy\":\"shipper\",\"confirmedAt\":\"2024-03-01T10:30:00Z\"}",
             null);

        // Đơn 7 (userId=8, PAYMENT_PENDING) → PENDING qua ZALOPAY
        save("7", 8L, new BigDecimal("9290000"), "VND", "ZALOPAY", "PENDING",
             null, null,
             "{\"zaloTransId\":null,\"paymentUrl\":\"https://zalopay.vn/pay/...\"}",
             "Chờ khách hàng xác nhận thanh toán ZaloPay.");

        // Đơn 8 (userId=4, CONFIRMED) → PAID qua MOMO
        save("8", 4L, new BigDecimal("4680000"), "VND", "MOMO", "PAID",
             "TXN-" + uuid(), now.minus(2, ChronoUnit.DAYS),
             "{\"momoTransId\":\"MM20240316008\",\"payUrl\":null}",
             null);

        // Đơn 9 (userId=5, DELIVERED) → PAID qua BANK_TRANSFER
        save("9", 5L, new BigDecimal("3528000"), "VND", "BANK_TRANSFER", "PAID",
             "TXN-" + uuid(), now.minus(22, ChronoUnit.DAYS),
             "{\"bank\":\"Techcombank\",\"reference\":\"TCB20240225009\"}",
             null);

        // Đơn 10 (userId=6, FAILED) → FAILED
        save("10", 6L, new BigDecimal("48990000"), "VND", "VNPAY", "FAILED",
             null, null,
             "{\"errorCode\":\"51\",\"message\":\"Tài khoản không đủ số dư\"}",
             "Ngân hàng từ chối giao dịch do không đủ số dư.");

        log.info("[PaymentData] Initialized {} payment records.", paymentRepo.count());
    }

    private void save(String orderId, Long userId, BigDecimal amount, String currency,
                       String method, String status, String transactionId, Instant paidAt,
                       String gatewayResponse, String notes) {
        if (paymentRepo.findByOrderId(orderId).isEmpty()) {
            PaymentJpaEntity e = PaymentJpaEntity.create(orderId, userId, amount, currency, method, status);
            e.setTransactionId(transactionId);
            e.setPaidAt(paidAt);
            e.setGatewayResponse(gatewayResponse);
            e.setNotes(notes);
            paymentRepo.save(e);
        }
    }

    private String uuid() {
        return UUID.randomUUID().toString().substring(0, 12).toUpperCase();
    }
}
