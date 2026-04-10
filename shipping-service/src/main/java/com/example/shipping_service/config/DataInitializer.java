package com.example.shipping_service.config;

import com.example.shipping_service.entity.ShipmentJpaEntity;
import com.example.shipping_service.repository.ShipmentJpaRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.time.temporal.ChronoUnit;

@Component
@Order(1)
@RequiredArgsConstructor
@Slf4j
public class DataInitializer implements CommandLineRunner {

    private final ShipmentJpaRepository shipmentRepo;

    @Override
    public void run(String... args) {
        if (shipmentRepo.count() > 0) {
            log.info("[ShippingData] Data already exists, skipping initialization.");
            return;
        }
        log.info("[ShippingData] Initializing shipment sample data...");

        Instant now = Instant.now();

        // Đơn 1 (userId=3, DELIVERED) → GHN, đã giao
        ShipmentJpaEntity s1 = ShipmentJpaEntity.create(
            "1", 3L, "DELIVERED",
            "Lê Văn User", "0923456789",
            "25 Bạch Đằng", "Đà Nẵng"
        );
        s1.setCarrier("GHN");
        s1.setTrackingNumber("GHN-20240308-001");
        s1.setWard("Thạch Thang");
        s1.setDistrict("Hải Châu");
        s1.setEstimatedDeliveryDate(now.minus(11, ChronoUnit.DAYS));
        s1.setActualDeliveryDate(now.minus(10, ChronoUnit.DAYS));
        s1.setNotes("Giao thành công, khách hàng đã nhận.");
        shipmentRepo.save(s1);

        // Đơn 2 (userId=3, CONFIRMED) → GHN, đang xử lý
        ShipmentJpaEntity s2 = ShipmentJpaEntity.create(
            "2", 3L, "PENDING",
            "Lê Văn User", "0923456789",
            "25 Bạch Đằng", "Đà Nẵng"
        );
        s2.setCarrier("GHN");
        s2.setTrackingNumber("GHN-20240315-002");
        s2.setWard("Thạch Thang");
        s2.setDistrict("Hải Châu");
        s2.setEstimatedDeliveryDate(now.plus(2, ChronoUnit.DAYS));
        s2.setNotes("Đơn hàng đã được xác nhận, chuẩn bị lấy hàng.");
        shipmentRepo.save(s2);

        // Đơn 3 (userId=4, SHIPPED) → GHTK, đang vận chuyển
        ShipmentJpaEntity s3 = ShipmentJpaEntity.create(
            "3", 4L, "IN_TRANSIT",
            "Phạm Thị Lan", "0934567890",
            "12 Trần Phú", "Thừa Thiên Huế"
        );
        s3.setCarrier("GHTK");
        s3.setTrackingNumber("GHTK-20240310-003");
        s3.setWard("Vĩnh Ninh");
        s3.setDistrict("Thành phố Huế");
        s3.setEstimatedDeliveryDate(now.plus(1, ChronoUnit.DAYS));
        s3.setNotes("Hàng đang trên đường vận chuyển từ kho Hà Nội.");
        shipmentRepo.save(s3);

        // Đơn 6 (userId=7, DELIVERED) → VNPOST, đã giao
        ShipmentJpaEntity s6 = ShipmentJpaEntity.create(
            "6", 7L, "DELIVERED",
            "Đặng Văn Hùng", "0967890123",
            "55 Võ Thị Sáu", "Hồ Chí Minh"
        );
        s6.setCarrier("VNPOST");
        s6.setTrackingNumber("VNP-20240223-006");
        s6.setWard("Phường 6");
        s6.setDistrict("Quận 3");
        s6.setEstimatedDeliveryDate(now.minus(18, ChronoUnit.DAYS));
        s6.setActualDeliveryDate(now.minus(17, ChronoUnit.DAYS));
        s6.setNotes("Giao thành công buổi sáng. Khách hàng ký nhận.");
        shipmentRepo.save(s6);

        // Đơn 8 (userId=4, CONFIRMED) → GHN, đang chuẩn bị
        ShipmentJpaEntity s8 = ShipmentJpaEntity.create(
            "8", 4L, "PENDING",
            "Phạm Thị Lan", "0934567890",
            "12 Trần Phú", "Thừa Thiên Huế"
        );
        s8.setCarrier("GHN");
        s8.setTrackingNumber("GHN-20240316-008");
        s8.setWard("Vĩnh Ninh");
        s8.setDistrict("Thành phố Huế");
        s8.setEstimatedDeliveryDate(now.plus(3, ChronoUnit.DAYS));
        s8.setNotes("Đơn hàng đang được đóng gói.");
        shipmentRepo.save(s8);

        // Đơn 9 (userId=5, DELIVERED) → JT_EXPRESS, đã giao
        ShipmentJpaEntity s9 = ShipmentJpaEntity.create(
            "9", 5L, "DELIVERED",
            "Hoàng Minh Tuấn", "0945678901",
            "67 Lê Văn Lương", "Hà Nội"
        );
        s9.setCarrier("JT_EXPRESS");
        s9.setTrackingNumber("JT-20240218-009");
        s9.setWard("Nhân Chính");
        s9.setDistrict("Thanh Xuân");
        s9.setEstimatedDeliveryDate(now.minus(23, ChronoUnit.DAYS));
        s9.setActualDeliveryDate(now.minus(22, ChronoUnit.DAYS));
        s9.setNotes("Giao thành công.");
        shipmentRepo.save(s9);

        // Đơn 5 (userId=6, CANCELLED) → GHTK, đã hoàn hàng
        ShipmentJpaEntity s5 = ShipmentJpaEntity.create(
            "5", 6L, "RETURNED",
            "Vũ Thị Hương", "0956789012",
            "33 Hùng Vương", "Đà Nẵng"
        );
        s5.setCarrier("GHTK");
        s5.setTrackingNumber("GHTK-20240308-005");
        s5.setWard("An Hải Bắc");
        s5.setDistrict("Sơn Trà");
        s5.setEstimatedDeliveryDate(now.minus(5, ChronoUnit.DAYS));
        s5.setNotes("Hoàn hàng do đơn hàng bị hủy theo yêu cầu khách hàng.");
        shipmentRepo.save(s5);

        // Đơn 7 (userId=8, PAYMENT_PENDING) → chưa tạo vận đơn
        ShipmentJpaEntity s7 = ShipmentJpaEntity.create(
            "7", 8L, "PENDING",
            "Ngô Thị Bích Ngọc", "0978901234",
            "89 Đinh Tiên Hoàng", "Hồ Chí Minh"
        );
        s7.setCarrier("GHN");
        s7.setWard("Đa Kao");
        s7.setDistrict("Quận 1");
        s7.setEstimatedDeliveryDate(now.plus(4, ChronoUnit.DAYS));
        s7.setNotes("Chờ xác nhận thanh toán trước khi tạo vận đơn.");
        shipmentRepo.save(s7);

        log.info("[ShippingData] Initialized {} shipment records.", shipmentRepo.count());
    }
}
