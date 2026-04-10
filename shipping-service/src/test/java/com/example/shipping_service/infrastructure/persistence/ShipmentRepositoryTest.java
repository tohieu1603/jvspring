package com.example.shipping_service.infrastructure.persistence;

import com.example.shipping_service.domain.ShipmentStatus;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.test.context.ActiveProfiles;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DataJpaTest
@ActiveProfiles("test")
class ShipmentRepositoryTest {

    @Autowired
    private ShipmentJpaRepository repository;

    // ---- helper factory ----

    private ShipmentJpaEntity makeShipment() {
        return ShipmentJpaEntity.create(
                "ORDER-001",
                1L,
                ShipmentStatus.PENDING.name(),
                "John Doe",
                "0901234567",
                "123 Main St",
                "Ho Chi Minh"
        );
    }

    private ShipmentJpaEntity makeShipment(String orderId, Long userId, String status) {
        return ShipmentJpaEntity.create(
                orderId,
                userId,
                status,
                "Recipient",
                "0900000000",
                "Some Address",
                "City"
        );
    }

    // ---- findByOrderId ----

    @Test
    void findByOrderId_returnsShipment_whenExists() {
        // given
        ShipmentJpaEntity saved = repository.save(makeShipment());

        // when
        Optional<ShipmentJpaEntity> result = repository.findByOrderId("ORDER-001");

        // then
        assertThat(result).isPresent();
        assertThat(result.get().getId()).isEqualTo(saved.getId());
        assertThat(result.get().getOrderId()).isEqualTo("ORDER-001");
        assertThat(result.get().getUserId()).isEqualTo(1L);
    }

    @Test
    void findByOrderId_returnsEmpty_whenOrderIdNotFound() {
        // given - nothing saved for this orderId

        // when
        Optional<ShipmentJpaEntity> result = repository.findByOrderId("NONEXISTENT-ORDER");

        // then
        assertThat(result).isEmpty();
    }

    // ---- findByUserId ----

    @Test
    void findByUserId_returnsAllShipmentsForUser() {
        // given
        repository.save(makeShipment("ORDER-001", 1L, ShipmentStatus.PENDING.name()));
        repository.save(makeShipment("ORDER-002", 1L, ShipmentStatus.PICKED_UP.name()));
        repository.save(makeShipment("ORDER-003", 2L, ShipmentStatus.PENDING.name())); // different user

        // when
        List<ShipmentJpaEntity> results = repository.findByUserId(1L);

        // then
        assertThat(results).hasSize(2);
        assertThat(results).extracting(ShipmentJpaEntity::getUserId).containsOnly(1L);
        assertThat(results).extracting(ShipmentJpaEntity::getOrderId)
                .containsExactlyInAnyOrder("ORDER-001", "ORDER-002");
    }

    @Test
    void findByUserId_returnsEmptyList_whenNoShipmentsForUser() {
        // given - no shipments saved for userId 99
        repository.save(makeShipment("ORDER-001", 1L, ShipmentStatus.PENDING.name()));

        // when
        List<ShipmentJpaEntity> results = repository.findByUserId(99L);

        // then
        assertThat(results).isEmpty();
    }

    // ---- findByStatus with Pageable ----

    @Test
    void findByStatus_returnsOnlyShipmentsWithMatchingStatus() {
        // given
        repository.save(makeShipment("ORDER-001", 1L, ShipmentStatus.PENDING.name()));
        repository.save(makeShipment("ORDER-002", 1L, ShipmentStatus.PENDING.name()));
        repository.save(makeShipment("ORDER-003", 2L, ShipmentStatus.PICKED_UP.name()));
        repository.save(makeShipment("ORDER-004", 2L, ShipmentStatus.DELIVERED.name()));

        // when
        Page<ShipmentJpaEntity> page = repository.findByStatus(
                ShipmentStatus.PENDING.name(), PageRequest.of(0, 10));

        // then
        assertThat(page.getTotalElements()).isEqualTo(2);
        assertThat(page.getContent()).extracting(ShipmentJpaEntity::getStatus)
                .containsOnly(ShipmentStatus.PENDING.name());
    }

    @Test
    void findByStatus_returnsEmptyPage_whenNoShipmentsMatchStatus() {
        // given
        repository.save(makeShipment("ORDER-001", 1L, ShipmentStatus.PENDING.name()));

        // when
        Page<ShipmentJpaEntity> page = repository.findByStatus(
                ShipmentStatus.DELIVERED.name(), PageRequest.of(0, 10));

        // then
        assertThat(page.getTotalElements()).isZero();
        assertThat(page.getContent()).isEmpty();
    }

    @Test
    void findByStatus_respectsPageablePageSizeAndNumber() {
        // given - 3 PENDING shipments
        repository.save(makeShipment("ORDER-001", 1L, ShipmentStatus.PENDING.name()));
        repository.save(makeShipment("ORDER-002", 1L, ShipmentStatus.PENDING.name()));
        repository.save(makeShipment("ORDER-003", 1L, ShipmentStatus.PENDING.name()));

        // when - page size 2, page 0 → 2 results; total = 3
        Page<ShipmentJpaEntity> firstPage = repository.findByStatus(
                ShipmentStatus.PENDING.name(), PageRequest.of(0, 2));

        // then
        assertThat(firstPage.getTotalElements()).isEqualTo(3);
        assertThat(firstPage.getContent()).hasSize(2);
        assertThat(firstPage.getTotalPages()).isEqualTo(2);

        // when - page 1 → 1 remaining result
        Page<ShipmentJpaEntity> secondPage = repository.findByStatus(
                ShipmentStatus.PENDING.name(), PageRequest.of(1, 2));

        // then
        assertThat(secondPage.getContent()).hasSize(1);
        assertThat(secondPage.isLast()).isTrue();
    }

    // ---- findByTrackingNumber ----

    @Test
    void findByTrackingNumber_returnsShipment_whenTrackingNumberExists() {
        // given
        ShipmentJpaEntity entity = makeShipment();
        entity.setTrackingNumber("TRK-12345");
        entity.setCarrier("GHN");
        repository.save(entity);

        // when
        Optional<ShipmentJpaEntity> result = repository.findByTrackingNumber("TRK-12345");

        // then
        assertThat(result).isPresent();
        assertThat(result.get().getTrackingNumber()).isEqualTo("TRK-12345");
        assertThat(result.get().getCarrier()).isEqualTo("GHN");
        assertThat(result.get().getOrderId()).isEqualTo("ORDER-001");
    }

    @Test
    void findByTrackingNumber_returnsEmpty_whenTrackingNumberNotFound() {
        // given - nothing saved with this tracking number

        // when
        Optional<ShipmentJpaEntity> result = repository.findByTrackingNumber("DOES-NOT-EXIST");

        // then
        assertThat(result).isEmpty();
    }

    // ---- Unique constraint on orderId ----

    @Test
    void save_throwsDataIntegrityViolationException_onDuplicateOrderId() {
        // given - first shipment saved successfully
        repository.save(makeShipment());

        // when - second shipment with same orderId
        ShipmentJpaEntity duplicate = ShipmentJpaEntity.create(
                "ORDER-001", // same orderId
                2L,
                ShipmentStatus.PENDING.name(),
                "Another Person",
                "0911111111",
                "789 Oak Ave",
                "Da Nang"
        );

        // then - unique constraint violation
        assertThatThrownBy(() -> {
            repository.save(duplicate);
            repository.flush(); // force the INSERT to be sent to H2
        }).isInstanceOf(DataIntegrityViolationException.class);
    }
}
