package com.example.voucher_service.config;

import com.example.voucher_service.entity.VoucherJpaEntity;
import com.example.voucher_service.repository.VoucherJpaRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.temporal.ChronoUnit;

@Component
@Order(1)
@RequiredArgsConstructor
@Slf4j
public class DataInitializer implements CommandLineRunner {

    private final VoucherJpaRepository voucherRepo;

    @Override
    public void run(String... args) {
        if (voucherRepo.count() > 0) {
            log.info("[VoucherData] Data already exists, skipping initialization.");
            return;
        }
        log.info("[VoucherData] Initializing voucher sample data...");

        Instant now = Instant.now();

        // WELCOME10 — 10% off, tối đa 50K, đơn tối thiểu 200K, tất cả users
        saveVoucher("WELCOME10", "PERCENTAGE",
                new BigDecimal("10"),
                new BigDecimal("200000"),
                new BigDecimal("50000"),
                null, 1,
                now.minus(30, ChronoUnit.DAYS),
                now.plus(180, ChronoUnit.DAYS),
                true, "ALL", null,
                "Giảm 10% cho đơn hàng từ 200.000đ, tối đa 50.000đ. Dành cho tất cả khách hàng.");

        // SALE20 — 20% off, tối đa 100K, hết hạn sau 30 ngày
        saveVoucher("SALE20", "PERCENTAGE",
                new BigDecimal("20"),
                new BigDecimal("300000"),
                new BigDecimal("100000"),
                500, 2,
                now,
                now.plus(30, ChronoUnit.DAYS),
                true, "ALL", null,
                "Giảm 20% cho đơn hàng từ 300.000đ, tối đa 100.000đ. Hạn sử dụng 30 ngày.");

        // FREESHIP — Miễn phí vận chuyển (giảm cố định 30K)
        saveVoucher("FREESHIP", "FIXED_AMOUNT",
                new BigDecimal("30000"),
                new BigDecimal("150000"),
                null,
                1000, 3,
                now.minus(7, ChronoUnit.DAYS),
                now.plus(90, ChronoUnit.DAYS),
                true, "ALL", null,
                "Miễn phí vận chuyển cho đơn hàng từ 150.000đ. Áp dụng không giới hạn lần dùng.");

        // VIP50 — Giảm cố định 50K, chỉ dành cho user VIP (userId 1, 2)
        saveVoucher("VIP50", "FIXED_AMOUNT",
                new BigDecimal("50000"),
                new BigDecimal("500000"),
                null,
                100, 1,
                now,
                now.plus(60, ChronoUnit.DAYS),
                true, "SPECIFIC", "1,2",
                "Giảm 50.000đ cho đơn hàng từ 500.000đ. Dành riêng cho khách VIP.");

        // FLASH30 — 30% off, tối đa 150K, giới hạn 100 lượt
        saveVoucher("FLASH30", "PERCENTAGE",
                new BigDecimal("30"),
                new BigDecimal("400000"),
                new BigDecimal("150000"),
                100, 1,
                now,
                now.plus(7, ChronoUnit.DAYS),
                true, "ALL", null,
                "Flash Sale! Giảm 30% tối đa 150.000đ cho đơn từ 400.000đ. Chỉ 100 lượt dùng.");

        // NEWYEAR — 15% off, tối đa 200K
        saveVoucher("NEWYEAR", "PERCENTAGE",
                new BigDecimal("15"),
                new BigDecimal("250000"),
                new BigDecimal("200000"),
                300, 2,
                now.minus(5, ChronoUnit.DAYS),
                now.plus(20, ChronoUnit.DAYS),
                true, "ALL", null,
                "Chào năm mới! Giảm 15% tối đa 200.000đ cho đơn từ 250.000đ.");

        // NEWUSER — 25% off dành riêng cho người dùng mới
        saveVoucher("NEWUSER", "PERCENTAGE",
                new BigDecimal("25"),
                new BigDecimal("100000"),
                new BigDecimal("75000"),
                null, 1,
                now,
                now.plus(365, ChronoUnit.DAYS),
                true, "NEW_USER", null,
                "Ưu đãi dành cho khách hàng mới! Giảm 25% tối đa 75.000đ cho đơn từ 100.000đ.");

        // SUMMER15 — 15% off, đã hết hạn (inactive)
        saveVoucher("SUMMER15", "PERCENTAGE",
                new BigDecimal("15"),
                new BigDecimal("200000"),
                new BigDecimal("80000"),
                200, 2,
                now.minus(60, ChronoUnit.DAYS),
                now.minus(1, ChronoUnit.DAYS),
                false, "ALL", null,
                "Ưu đãi mùa hè đã kết thúc.");

        log.info("[VoucherData] Initialized {} vouchers.", voucherRepo.count());
    }

    private void saveVoucher(String code, String type, BigDecimal discountValue,
                              BigDecimal minOrderAmount, BigDecimal maxDiscountAmount,
                              Integer usageLimit, Integer usageLimitPerUser,
                              Instant startDate, Instant endDate,
                              boolean active, String targetUserType, String targetUserIds,
                              String description) {
        if (voucherRepo.findByCode(code).isEmpty()) {
            VoucherJpaEntity v = new VoucherJpaEntity();
            v.setCode(code);
            v.setType(type);
            v.setDiscountValue(discountValue);
            v.setMinOrderAmount(minOrderAmount);
            v.setMaxDiscountAmount(maxDiscountAmount);
            v.setUsageLimit(usageLimit);
            v.setUsageLimitPerUser(usageLimitPerUser);
            v.setUsedCount(0);
            v.setStartDate(startDate);
            v.setEndDate(endDate);
            v.setActive(active);
            v.setTargetUserType(targetUserType);
            v.setTargetUserIds(targetUserIds);
            v.setDescription(description);
            voucherRepo.save(v);
        }
    }
}
