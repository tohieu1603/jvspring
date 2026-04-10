package com.example.shipping_service.dto;

public class TrackingInfoDTO {

    private String trackingNumber;
    private String carrier;
    private String status;
    private String city;
    private String estimatedDeliveryDate;
    private String actualDeliveryDate;

    public TrackingInfoDTO(String trackingNumber, String carrier, String status, String city,
                           String estimatedDeliveryDate, String actualDeliveryDate) {
        this.trackingNumber = trackingNumber;
        this.carrier = carrier;
        this.status = status;
        this.city = city;
        this.estimatedDeliveryDate = estimatedDeliveryDate;
        this.actualDeliveryDate = actualDeliveryDate;
    }

    public String getTrackingNumber() { return trackingNumber; }
    public String getCarrier() { return carrier; }
    public String getStatus() { return status; }
    public String getCity() { return city; }
    public String getEstimatedDeliveryDate() { return estimatedDeliveryDate; }
    public String getActualDeliveryDate() { return actualDeliveryDate; }
}
