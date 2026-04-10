package com.example.inventory_service.config;

import com.example.inventory_service.infrastructure.persistence.jpa.entity.InventoryJpaEntity;
import com.example.inventory_service.infrastructure.persistence.jpa.repository.InventoryJpaRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

@Component
@Order(1)
@RequiredArgsConstructor
@Slf4j
public class DataInitializer implements CommandLineRunner {

    private final InventoryJpaRepository inventoryRepo;

    @Override
    public void run(String... args) {
        if (inventoryRepo.count() > 0) {
            log.info("[InventoryData] Data already exists, skipping initialization.");
            return;
        }
        log.info("[InventoryData] Initializing inventory sample data...");

        // ── iPhone 15 Pro Max variants ──────────────────────────────────────────
        // NOTE: productId here corresponds to variant IDs from catalog-service.
        // In a real system these would be resolved via the catalog API.
        // For dev/test purposes we use sequential IDs matching catalog init order.

        // iPhone 15 Pro Max
        save(1L,  "IP15PMBLK256", 150, 10);
        save(2L,  "IP15PMBLK512", 100, 10);
        save(3L,  "IP15PMGLD256",  80, 10);

        // Samsung Galaxy S24 Ultra
        save(4L,  "S24UBLK256",   120, 10);
        save(5L,  "S24UGLK512",    80, 10);
        save(6L,  "S24UPPL256",    60, 10);

        // Xiaomi 14 Pro
        save(7L,  "XM14PBLK512",  200, 10);
        save(8L,  "XM14PWHT512",  150, 10);
        save(9L,  "XM14PBLK1TB", 100, 10);

        // MacBook Pro M3
        save(10L, "MBP14M316512",  50, 5);
        save(11L, "MBP14M3161TB",  40, 5);
        save(12L, "MBP14M3321TB",  30, 5);

        // Dell XPS 15
        save(13L, "DXPS15321TB",   40, 5);
        save(14L, "DXPS15322TB",   25, 5);

        // ASUS ROG Strix
        save(15L, "ROGST16321TB",  60, 5);
        save(16L, "ROGST16641TB",  35, 5);

        // Áo thun Uniqlo
        save(17L, "UNQAIR-BLK-S", 300, 20);
        save(18L, "UNQAIR-BLK-M", 400, 20);
        save(19L, "UNQAIR-BLK-L", 350, 20);
        save(20L, "UNQAIR-WHT-M", 400, 20);

        // Quần jean Levi's
        save(21L, "LV501-BLU-30", 200, 20);
        save(22L, "LV501-BLU-32", 200, 20);
        save(23L, "LV501-BLK-32", 150, 20);

        // Áo khoác Nike
        save(24L, "NTF-BLK-S",    150, 20);
        save(25L, "NTF-BLK-M",    200, 20);
        save(26L, "NTF-NVY-M",    180, 20);
        save(27L, "NTF-NVY-L",    160, 20);

        // Nike Air Max 90
        save(28L, "NAM90-WHT-39",  80, 10);
        save(29L, "NAM90-WHT-40", 100, 10);
        save(30L, "NAM90-WHT-41", 120, 10);
        save(31L, "NAM90-BLK-42",  90, 10);

        // Adidas Ultraboost
        save(32L, "AUB23-WHT-40", 100, 10);
        save(33L, "AUB23-WHT-41", 120, 10);
        save(34L, "AUB23-BLK-42",  80, 10);
        save(35L, "AUB23-BLU-43",  60, 10);

        // Converse Chuck Taylor
        save(36L, "CONV-BLK-39",  200, 20);
        save(37L, "CONV-WHT-40",  250, 20);
        save(38L, "CONV-RED-41",  180, 20);
        save(39L, "CONV-BLU-42",  150, 20);

        // AirPods Pro 2
        save(40L, "APP2-WHT",     200, 15);

        // Samsung Galaxy Watch 6
        save(41L, "GW6C-BLK-43",  120, 10);
        save(42L, "GW6C-SLV-43",   80, 10);

        // Anker PowerBank
        save(43L, "ANK-PWR20K-BLK", 300, 20);
        save(44L, "ANK-PWR20K-WHT", 200, 20);

        // Philips Air Fryer
        save(45L, "PHL-AF7L-BLK",  150, 10);

        // Xiaomi Robot Vacuum
        save(46L, "XM-RBX20-WHT",   80, 5);

        // MAC Lipstick
        save(47L, "MAC-MATTE-RUBY", 500, 30);
        save(48L, "MAC-MATTE-MBLK", 300, 30);

        // Anessa Sunscreen
        save(49L, "ANES-UV60ML",    400, 30);
        save(50L, "ANES-UV90ML",    300, 30);

        log.info("[InventoryData] Initialized {} inventory records.", inventoryRepo.count());
    }

    private void save(Long productId, String sku, int quantity, int minStockLevel) {
        if (!inventoryRepo.existsBySku(sku)) {
            InventoryJpaEntity entity = InventoryJpaEntity.builder()
                    .productId(productId)
                    .sku(sku)
                    .quantity(quantity)
                    .reservedQuantity(0)
                    .minStockLevel(minStockLevel)
                    .build();
            inventoryRepo.save(entity);
        }
    }
}
