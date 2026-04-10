package com.example.shipping_service.dto;

import jakarta.validation.constraints.NotBlank;

public class AssignTrackingRequest {

    @NotBlank
    private String carrier;

    @NotBlank
    private String trackingNumber;

    public AssignTrackingRequest() {}

    public String getCarrier() { return carrier; }
    public String getTrackingNumber() { return trackingNumber; }

    public void setCarrier(String carrier) { this.carrier = carrier; }
    public void setTrackingNumber(String trackingNumber) { this.trackingNumber = trackingNumber; }
}
