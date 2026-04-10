package com.example.shipping_service.domain;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class ShipmentStatusTest {

    // ---- PENDING transitions ----

    @Test
    void pending_canTransitionTo_pickedUp() {
        // given
        ShipmentStatus from = ShipmentStatus.PENDING;
        // when / then
        assertThat(from.canTransitionTo(ShipmentStatus.PICKED_UP)).isTrue();
    }

    @Test
    void pending_canTransitionTo_failed() {
        assertThat(ShipmentStatus.PENDING.canTransitionTo(ShipmentStatus.FAILED)).isTrue();
    }

    @Test
    void pending_canTransitionTo_returned() {
        // PENDING -> RETURNED is allowed per the state machine
        assertThat(ShipmentStatus.PENDING.canTransitionTo(ShipmentStatus.RETURNED)).isTrue();
    }

    @Test
    void pending_cannotTransitionTo_delivered() {
        // given
        ShipmentStatus from = ShipmentStatus.PENDING;
        // when / then
        assertThat(from.canTransitionTo(ShipmentStatus.DELIVERED)).isFalse();
    }

    @Test
    void pending_cannotTransitionTo_inTransit() {
        assertThat(ShipmentStatus.PENDING.canTransitionTo(ShipmentStatus.IN_TRANSIT)).isFalse();
    }

    @Test
    void pending_cannotTransitionTo_outForDelivery() {
        assertThat(ShipmentStatus.PENDING.canTransitionTo(ShipmentStatus.OUT_FOR_DELIVERY)).isFalse();
    }

    // ---- PICKED_UP transitions ----

    @Test
    void pickedUp_canTransitionTo_inTransit() {
        // given
        ShipmentStatus from = ShipmentStatus.PICKED_UP;
        // when / then
        assertThat(from.canTransitionTo(ShipmentStatus.IN_TRANSIT)).isTrue();
    }

    @Test
    void pickedUp_canTransitionTo_failed() {
        assertThat(ShipmentStatus.PICKED_UP.canTransitionTo(ShipmentStatus.FAILED)).isTrue();
    }

    @Test
    void pickedUp_cannotTransitionTo_delivered() {
        // given
        ShipmentStatus from = ShipmentStatus.PICKED_UP;
        // when / then
        assertThat(from.canTransitionTo(ShipmentStatus.DELIVERED)).isFalse();
    }

    @Test
    void pickedUp_cannotTransitionTo_pending() {
        assertThat(ShipmentStatus.PICKED_UP.canTransitionTo(ShipmentStatus.PENDING)).isFalse();
    }

    @Test
    void pickedUp_cannotTransitionTo_outForDelivery() {
        assertThat(ShipmentStatus.PICKED_UP.canTransitionTo(ShipmentStatus.OUT_FOR_DELIVERY)).isFalse();
    }

    // ---- IN_TRANSIT transitions ----

    @Test
    void inTransit_canTransitionTo_outForDelivery() {
        // given
        ShipmentStatus from = ShipmentStatus.IN_TRANSIT;
        // when / then
        assertThat(from.canTransitionTo(ShipmentStatus.OUT_FOR_DELIVERY)).isTrue();
    }

    @Test
    void inTransit_canTransitionTo_failed() {
        assertThat(ShipmentStatus.IN_TRANSIT.canTransitionTo(ShipmentStatus.FAILED)).isTrue();
    }

    @Test
    void inTransit_cannotTransitionTo_delivered() {
        assertThat(ShipmentStatus.IN_TRANSIT.canTransitionTo(ShipmentStatus.DELIVERED)).isFalse();
    }

    @Test
    void inTransit_cannotTransitionTo_pending() {
        assertThat(ShipmentStatus.IN_TRANSIT.canTransitionTo(ShipmentStatus.PENDING)).isFalse();
    }

    // ---- OUT_FOR_DELIVERY transitions ----

    @Test
    void outForDelivery_canTransitionTo_delivered() {
        // given
        ShipmentStatus from = ShipmentStatus.OUT_FOR_DELIVERY;
        // when / then
        assertThat(from.canTransitionTo(ShipmentStatus.DELIVERED)).isTrue();
    }

    @Test
    void outForDelivery_canTransitionTo_failed() {
        assertThat(ShipmentStatus.OUT_FOR_DELIVERY.canTransitionTo(ShipmentStatus.FAILED)).isTrue();
    }

    @Test
    void outForDelivery_cannotTransitionTo_inTransit() {
        // given - cannot go backwards
        ShipmentStatus from = ShipmentStatus.OUT_FOR_DELIVERY;
        // when / then
        assertThat(from.canTransitionTo(ShipmentStatus.IN_TRANSIT)).isFalse();
    }

    @Test
    void outForDelivery_cannotTransitionTo_pending() {
        assertThat(ShipmentStatus.OUT_FOR_DELIVERY.canTransitionTo(ShipmentStatus.PENDING)).isFalse();
    }

    @Test
    void outForDelivery_cannotTransitionTo_pickedUp() {
        assertThat(ShipmentStatus.OUT_FOR_DELIVERY.canTransitionTo(ShipmentStatus.PICKED_UP)).isFalse();
    }

    // ---- Terminal states: DELIVERED ----

    @Test
    void delivered_cannotTransitionTo_pending() {
        assertThat(ShipmentStatus.DELIVERED.canTransitionTo(ShipmentStatus.PENDING)).isFalse();
    }

    @Test
    void delivered_cannotTransitionTo_pickedUp() {
        assertThat(ShipmentStatus.DELIVERED.canTransitionTo(ShipmentStatus.PICKED_UP)).isFalse();
    }

    @Test
    void delivered_cannotTransitionTo_inTransit() {
        assertThat(ShipmentStatus.DELIVERED.canTransitionTo(ShipmentStatus.IN_TRANSIT)).isFalse();
    }

    @Test
    void delivered_cannotTransitionTo_outForDelivery() {
        assertThat(ShipmentStatus.DELIVERED.canTransitionTo(ShipmentStatus.OUT_FOR_DELIVERY)).isFalse();
    }

    @Test
    void delivered_cannotTransitionTo_failed() {
        assertThat(ShipmentStatus.DELIVERED.canTransitionTo(ShipmentStatus.FAILED)).isFalse();
    }

    @Test
    void delivered_canTransitionTo_returned() {
        // DELIVERED -> RETURNED is allowed to support the return flow
        assertThat(ShipmentStatus.DELIVERED.canTransitionTo(ShipmentStatus.RETURNED)).isTrue();
    }

    // ---- Terminal states: FAILED ----

    @Test
    void failed_cannotTransitionTo_pending() {
        assertThat(ShipmentStatus.FAILED.canTransitionTo(ShipmentStatus.PENDING)).isFalse();
    }

    @Test
    void failed_cannotTransitionTo_pickedUp() {
        assertThat(ShipmentStatus.FAILED.canTransitionTo(ShipmentStatus.PICKED_UP)).isFalse();
    }

    @Test
    void failed_cannotTransitionTo_inTransit() {
        assertThat(ShipmentStatus.FAILED.canTransitionTo(ShipmentStatus.IN_TRANSIT)).isFalse();
    }

    @Test
    void failed_cannotTransitionTo_outForDelivery() {
        assertThat(ShipmentStatus.FAILED.canTransitionTo(ShipmentStatus.OUT_FOR_DELIVERY)).isFalse();
    }

    @Test
    void failed_cannotTransitionTo_delivered() {
        assertThat(ShipmentStatus.FAILED.canTransitionTo(ShipmentStatus.DELIVERED)).isFalse();
    }

    @Test
    void failed_cannotTransitionTo_returned() {
        assertThat(ShipmentStatus.FAILED.canTransitionTo(ShipmentStatus.RETURNED)).isFalse();
    }

    // ---- Terminal states: RETURNED ----

    @Test
    void returned_cannotTransitionTo_pending() {
        assertThat(ShipmentStatus.RETURNED.canTransitionTo(ShipmentStatus.PENDING)).isFalse();
    }

    @Test
    void returned_cannotTransitionTo_pickedUp() {
        assertThat(ShipmentStatus.RETURNED.canTransitionTo(ShipmentStatus.PICKED_UP)).isFalse();
    }

    @Test
    void returned_cannotTransitionTo_inTransit() {
        assertThat(ShipmentStatus.RETURNED.canTransitionTo(ShipmentStatus.IN_TRANSIT)).isFalse();
    }

    @Test
    void returned_cannotTransitionTo_outForDelivery() {
        assertThat(ShipmentStatus.RETURNED.canTransitionTo(ShipmentStatus.OUT_FOR_DELIVERY)).isFalse();
    }

    @Test
    void returned_cannotTransitionTo_delivered() {
        assertThat(ShipmentStatus.RETURNED.canTransitionTo(ShipmentStatus.DELIVERED)).isFalse();
    }

    @Test
    void returned_cannotTransitionTo_failed() {
        assertThat(ShipmentStatus.RETURNED.canTransitionTo(ShipmentStatus.FAILED)).isFalse();
    }
}
