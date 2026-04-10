package com.example.shipping_service.application;

import com.example.shipping_service.application.dto.CreateShipmentRequest;
import com.example.shipping_service.application.dto.ShipmentDTO;
import com.example.shipping_service.application.dto.TrackingInfoDTO;
import com.example.shipping_service.domain.ShipmentStatus;
import com.example.shipping_service.exception.DuplicateShipmentException;
import com.example.shipping_service.exception.InvalidShipmentStateException;
import com.example.shipping_service.exception.ShipmentAccessDeniedException;
import com.example.shipping_service.exception.ShipmentNotFoundException;
import com.example.shipping_service.infrastructure.persistence.ShipmentJpaEntity;
import com.example.shipping_service.infrastructure.persistence.ShipmentJpaRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
class ShipmentApplicationServiceTest {

    @Mock
    private ShipmentJpaRepository shipmentRepository;

    @InjectMocks
    private ShipmentApplicationService service;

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

    // ---- createShipment ----

    @Test
    void createShipment_success_savesEntityAndReturnsDTO() {
        // given
        CreateShipmentRequest req = new CreateShipmentRequest();
        req.setOrderId("ORDER-001");
        req.setUserId(1L);
        req.setRecipientName("John Doe");
        req.setRecipientPhone("0901234567");
        req.setAddressLine("123 Main St");
        req.setCity("Ho Chi Minh");

        ShipmentJpaEntity saved = makeShipment();

        given(shipmentRepository.findByOrderId("ORDER-001")).willReturn(Optional.empty());
        given(shipmentRepository.save(any(ShipmentJpaEntity.class))).willReturn(saved);

        // when
        ShipmentDTO result = service.createShipment(req);

        // then
        assertThat(result).isNotNull();
        assertThat(result.getOrderId()).isEqualTo("ORDER-001");
        assertThat(result.getUserId()).isEqualTo(1L);
        assertThat(result.getStatus()).isEqualTo(ShipmentStatus.PENDING.name());
        verify(shipmentRepository).save(any(ShipmentJpaEntity.class));
    }

    @Test
    void createShipment_throwsDuplicateShipmentException_whenOrderAlreadyExists() {
        // given
        CreateShipmentRequest req = new CreateShipmentRequest();
        req.setOrderId("ORDER-001");
        req.setUserId(1L);
        req.setRecipientName("John Doe");
        req.setRecipientPhone("0901234567");
        req.setAddressLine("123 Main St");
        req.setCity("Ho Chi Minh");

        given(shipmentRepository.findByOrderId("ORDER-001")).willReturn(Optional.of(makeShipment()));

        // when / then
        assertThatThrownBy(() -> service.createShipment(req))
                .isInstanceOf(DuplicateShipmentException.class)
                .hasMessageContaining("ORDER-001");
    }

    // ---- getShipmentForUser ----

    @Test
    void getShipmentForUser_success_whenUserIdMatches() {
        // given
        ShipmentJpaEntity entity = makeShipment();
        given(shipmentRepository.findById(1L)).willReturn(Optional.of(entity));

        // when
        ShipmentDTO result = service.getShipmentForUser(1L, 1L, false);

        // then
        assertThat(result.getOrderId()).isEqualTo("ORDER-001");
        assertThat(result.getUserId()).isEqualTo(1L);
    }

    @Test
    void getShipmentForUser_throwsAccessDenied_whenUserIdMismatchAndNotAdmin() {
        // given
        ShipmentJpaEntity entity = makeShipment(); // userId = 1L
        given(shipmentRepository.findById(1L)).willReturn(Optional.of(entity));

        // when / then
        assertThatThrownBy(() -> service.getShipmentForUser(1L, 99L, false))
                .isInstanceOf(ShipmentAccessDeniedException.class)
                .hasMessageContaining("Access denied");
    }

    @Test
    void getShipmentForUser_success_whenIsAdmin_regardlessOfUserId() {
        // given
        ShipmentJpaEntity entity = makeShipment(); // userId = 1L
        given(shipmentRepository.findById(1L)).willReturn(Optional.of(entity));

        // when - admin with a completely different userId
        ShipmentDTO result = service.getShipmentForUser(1L, 999L, true);

        // then
        assertThat(result).isNotNull();
        assertThat(result.getOrderId()).isEqualTo("ORDER-001");
    }

    // ---- getShipmentByOrderForUser ----

    @Test
    void getShipmentByOrderForUser_success_whenUserIdMatches() {
        // given
        ShipmentJpaEntity entity = makeShipment();
        given(shipmentRepository.findByOrderId("ORDER-001")).willReturn(Optional.of(entity));

        // when
        ShipmentDTO result = service.getShipmentByOrderForUser("ORDER-001", 1L, false);

        // then
        assertThat(result.getOrderId()).isEqualTo("ORDER-001");
    }

    @Test
    void getShipmentByOrderForUser_throwsAccessDenied_whenUserIdMismatchAndNotAdmin() {
        // given
        ShipmentJpaEntity entity = makeShipment(); // userId = 1L
        given(shipmentRepository.findByOrderId("ORDER-001")).willReturn(Optional.of(entity));

        // when / then
        assertThatThrownBy(() -> service.getShipmentByOrderForUser("ORDER-001", 42L, false))
                .isInstanceOf(ShipmentAccessDeniedException.class)
                .hasMessageContaining("Access denied");
    }

    @Test
    void getShipmentByOrderForUser_success_whenIsAdmin_regardlessOfUserId() {
        // given
        ShipmentJpaEntity entity = makeShipment(); // userId = 1L
        given(shipmentRepository.findByOrderId("ORDER-001")).willReturn(Optional.of(entity));

        // when
        ShipmentDTO result = service.getShipmentByOrderForUser("ORDER-001", 999L, true);

        // then
        assertThat(result).isNotNull();
        assertThat(result.getOrderId()).isEqualTo("ORDER-001");
    }

    // ---- updateStatus ----

    @Test
    void updateStatus_success_validTransition_pendingToPickedUp() {
        // given
        ShipmentJpaEntity entity = makeShipment(); // status = PENDING
        given(shipmentRepository.findById(1L)).willReturn(Optional.of(entity));
        given(shipmentRepository.save(entity)).willReturn(entity);

        // when
        ShipmentDTO result = service.updateStatus(1L, "PICKED_UP", null);

        // then
        assertThat(result).isNotNull();
        // entity status was mutated before save
        assertThat(entity.getStatus()).isEqualTo("PICKED_UP");
        verify(shipmentRepository).save(entity);
    }

    @Test
    void updateStatus_throwsInvalidShipmentStateException_forIllegalTransition() {
        // given - DELIVERED is a terminal state
        ShipmentJpaEntity entity = makeShipment();
        entity.setStatus(ShipmentStatus.DELIVERED.name());
        given(shipmentRepository.findById(1L)).willReturn(Optional.of(entity));

        // when / then
        assertThatThrownBy(() -> service.updateStatus(1L, "IN_TRANSIT", null))
                .isInstanceOf(InvalidShipmentStateException.class)
                .hasMessageContaining("Cannot transition");
    }

    @Test
    void updateStatus_throwsIllegalArgumentException_forInvalidStatusString() {
        // given - no repo stub needed; status validation fires before any repo call

        // when / then — IllegalArgumentException is thrown before repo lookup
        assertThatThrownBy(() -> service.updateStatus(1L, "BOGUS_STATUS", null))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Invalid shipment status");
    }

    // ---- markDelivered ----

    @Test
    void markDelivered_success_whenStatusIsOutForDelivery() {
        // given
        ShipmentJpaEntity entity = makeShipment();
        entity.setStatus(ShipmentStatus.OUT_FOR_DELIVERY.name());
        given(shipmentRepository.findById(1L)).willReturn(Optional.of(entity));
        given(shipmentRepository.save(entity)).willReturn(entity);

        // when
        ShipmentDTO result = service.markDelivered(1L);

        // then
        assertThat(result).isNotNull();
        assertThat(entity.getStatus()).isEqualTo(ShipmentStatus.DELIVERED.name());
        assertThat(entity.getActualDeliveryDate()).isNotNull();
    }

    @Test
    void markDelivered_throwsInvalidShipmentStateException_whenStatusIsPending() {
        // given
        ShipmentJpaEntity entity = makeShipment(); // status = PENDING
        given(shipmentRepository.findById(1L)).willReturn(Optional.of(entity));

        // when / then
        assertThatThrownBy(() -> service.markDelivered(1L))
                .isInstanceOf(InvalidShipmentStateException.class)
                .hasMessageContaining("Must be OUT_FOR_DELIVERY");
    }

    @Test
    void markDelivered_throwsInvalidShipmentStateException_whenAlreadyDelivered() {
        // given - terminal state, cannot re-deliver
        ShipmentJpaEntity entity = makeShipment();
        entity.setStatus(ShipmentStatus.DELIVERED.name());
        given(shipmentRepository.findById(1L)).willReturn(Optional.of(entity));

        // when / then
        assertThatThrownBy(() -> service.markDelivered(1L))
                .isInstanceOf(InvalidShipmentStateException.class)
                .hasMessageContaining("Must be OUT_FOR_DELIVERY");
    }

    // ---- assignTracking ----

    @Test
    void assignTracking_success_setsCarrierAndTrackingNumber() {
        // given
        ShipmentJpaEntity entity = makeShipment();
        given(shipmentRepository.findById(1L)).willReturn(Optional.of(entity));
        given(shipmentRepository.findByTrackingNumber("TRK-12345")).willReturn(Optional.empty());
        given(shipmentRepository.save(entity)).willReturn(entity);

        // when
        ShipmentDTO result = service.assignTracking(1L, "GHN", "TRK-12345");

        // then
        assertThat(result).isNotNull();
        assertThat(entity.getCarrier()).isEqualTo("GHN");
        assertThat(entity.getTrackingNumber()).isEqualTo("TRK-12345");
        verify(shipmentRepository).save(entity);
    }

    @Test
    void assignTracking_throwsIllegalArgumentException_forInvalidCarrier() {
        // given - carrier validation runs before repo lookup; no stubbing required

        // when / then
        assertThatThrownBy(() -> service.assignTracking(1L, "UNKNOWN_CARRIER", "TRK-99"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Invalid carrier");
    }

    @Test
    void assignTracking_throwsIllegalStateException_whenShipmentIsDelivered() {
        // given - DELIVERED is a terminal state that blocks modifications
        ShipmentJpaEntity entity = makeShipment();
        entity.setStatus(ShipmentStatus.DELIVERED.name());
        given(shipmentRepository.findById(1L)).willReturn(Optional.of(entity));

        // when / then
        assertThatThrownBy(() -> service.assignTracking(1L, "GHN", "TRK-99"))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Cannot modify shipment in DELIVERED state");
    }

    @Test
    void assignTracking_throwsIllegalArgumentException_whenTrackingNumberUsedByAnotherShipment() {
        // given - tracking number already belongs to shipment id=99, but we are assigning to id=1
        ShipmentJpaEntity entity = makeShipment();
        // Simulate a persisted "other" entity whose id is 99 (different from the 1L we are updating)
        ShipmentJpaEntity other = ShipmentJpaEntity.create(
                "ORDER-999", 2L, ShipmentStatus.PENDING.name(),
                "Other", "0909000000", "Other St", "Hanoi");
        // Reflectively set id=99 so the service sees it as a different row
        try {
            java.lang.reflect.Field idField = ShipmentJpaEntity.class.getDeclaredField("id");
            idField.setAccessible(true);
            idField.set(other, 99L);
        } catch (Exception e) {
            throw new RuntimeException(e);
        }

        given(shipmentRepository.findById(1L)).willReturn(Optional.of(entity));
        given(shipmentRepository.findByTrackingNumber("TRK-DUPE")).willReturn(Optional.of(other));

        // when / then — service should reject because 99 != 1
        assertThatThrownBy(() -> service.assignTracking(1L, "GHN", "TRK-DUPE"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("already used");
    }

    // ---- setEstimatedDelivery ----

    @Test
    void setEstimatedDelivery_throwsIllegalStateException_whenShipmentIsReturned() {
        // given - RETURNED is a terminal state that blocks modifications
        ShipmentJpaEntity entity = makeShipment();
        entity.setStatus(ShipmentStatus.RETURNED.name());
        given(shipmentRepository.findById(1L)).willReturn(Optional.of(entity));

        // when / then
        assertThatThrownBy(() -> service.setEstimatedDelivery(1L, Instant.now().plusSeconds(86400)))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Cannot modify shipment in RETURNED state");
    }

    @Test
    void setEstimatedDelivery_throwsIllegalStateException_whenShipmentIsFailed() {
        // given
        ShipmentJpaEntity entity = makeShipment();
        entity.setStatus(ShipmentStatus.FAILED.name());
        given(shipmentRepository.findById(1L)).willReturn(Optional.of(entity));

        // when / then
        assertThatThrownBy(() -> service.setEstimatedDelivery(1L, Instant.now().plusSeconds(86400)))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Cannot modify shipment in FAILED state");
    }

    // ---- getMyShipments ----

    @Test
    void getMyShipments_returnsListOfDTOsForUserId() {
        // given
        ShipmentJpaEntity e1 = makeShipment();
        ShipmentJpaEntity e2 = ShipmentJpaEntity.create(
                "ORDER-002", 1L, ShipmentStatus.PICKED_UP.name(),
                "Jane", "0912345678", "456 Elm St", "Hanoi");
        given(shipmentRepository.findByUserId(1L)).willReturn(List.of(e1, e2));

        // when
        List<ShipmentDTO> results = service.getMyShipments(1L);

        // then
        assertThat(results).hasSize(2);
        assertThat(results).extracting(ShipmentDTO::getUserId).containsOnly(1L);
        assertThat(results).extracting(ShipmentDTO::getOrderId)
                .containsExactlyInAnyOrder("ORDER-001", "ORDER-002");
    }

    @Test
    void getMyShipments_returnsEmptyList_whenNoShipmentsForUser() {
        // given
        given(shipmentRepository.findByUserId(99L)).willReturn(List.of());

        // when
        List<ShipmentDTO> results = service.getMyShipments(99L);

        // then
        assertThat(results).isEmpty();
    }

    // ---- getTrackingInfo ----

    @Test
    void getTrackingInfo_returnsTrackingInfoDTO_withNoPII() {
        // given
        ShipmentJpaEntity entity = makeShipment();
        entity.setCarrier("GHN");
        entity.setTrackingNumber("TRK-12345");
        given(shipmentRepository.findByTrackingNumber("TRK-12345")).willReturn(Optional.of(entity));

        // when
        TrackingInfoDTO result = service.getTrackingInfo("TRK-12345");

        // then
        assertThat(result).isNotNull();
        assertThat(result.getTrackingNumber()).isEqualTo("TRK-12345");
        assertThat(result.getCarrier()).isEqualTo("GHN");
        assertThat(result.getStatus()).isEqualTo(ShipmentStatus.PENDING.name());
        assertThat(result.getCity()).isEqualTo("Ho Chi Minh");
        // no PII: recipientName, recipientPhone, addressLine are NOT in TrackingInfoDTO
    }

    @Test
    void getTrackingInfo_throwsShipmentNotFoundException_whenTrackingNumberNotFound() {
        // given
        given(shipmentRepository.findByTrackingNumber("NONEXISTENT")).willReturn(Optional.empty());

        // when / then
        assertThatThrownBy(() -> service.getTrackingInfo("NONEXISTENT"))
                .isInstanceOf(ShipmentNotFoundException.class)
                .hasMessageContaining("NONEXISTENT");
    }
}
