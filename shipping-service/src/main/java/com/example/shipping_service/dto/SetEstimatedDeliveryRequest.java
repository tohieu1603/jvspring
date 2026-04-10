package com.example.shipping_service.dto;

import jakarta.validation.constraints.Future;
import jakarta.validation.constraints.NotNull;

import java.time.Instant;

public class SetEstimatedDeliveryRequest {

    @NotNull
    @Future
    private Instant estimatedDeliveryDate;

    public SetEstimatedDeliveryRequest() {}

    public Instant getEstimatedDeliveryDate() { return estimatedDeliveryDate; }

    public void setEstimatedDeliveryDate(Instant estimatedDeliveryDate) {
        this.estimatedDeliveryDate = estimatedDeliveryDate;
    }
}
