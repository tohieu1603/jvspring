package com.example.shipping_service.entity;

public enum ShipmentStatus {
    PENDING,
    PICKED_UP,
    IN_TRANSIT,
    OUT_FOR_DELIVERY,
    DELIVERED,
    FAILED,
    RETURNED;

    public boolean canTransitionTo(ShipmentStatus next) {
        return switch (this) {
            case PENDING -> next == PICKED_UP || next == FAILED || next == RETURNED;
            case PICKED_UP -> next == IN_TRANSIT || next == FAILED;
            case IN_TRANSIT -> next == OUT_FOR_DELIVERY || next == FAILED;
            case OUT_FOR_DELIVERY -> next == DELIVERED || next == FAILED;
            // DELIVERED can transition to RETURNED to support the return flow
            case DELIVERED -> next == RETURNED;
            case FAILED, RETURNED -> false; // terminal states
        };
    }
}
