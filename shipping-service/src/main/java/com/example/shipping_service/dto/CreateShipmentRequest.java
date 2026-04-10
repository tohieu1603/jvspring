package com.example.shipping_service.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;

public class CreateShipmentRequest {

    @NotBlank
    private String orderId;

    @NotNull
    private Long userId;

    private String carrier;

    @NotBlank
    private String recipientName;

    /**
     * Vietnamese phone numbers: 10 digits starting with 0, or +84 followed by 9 digits.
     * Covers Viettel, Vinaphone, Mobifone, Vietnamobile, Gmobile prefixes.
     */
    @NotBlank
    @Pattern(
        regexp = "^(0|\\+84)(3[2-9]|5[25689]|7[06-9]|8[1-9]|9[0-9])\\d{7}$",
        message = "must be a valid Vietnamese phone number (e.g. 0901234567 or +84901234567)"
    )
    private String recipientPhone;

    @NotBlank
    private String addressLine;

    private String ward;

    @NotBlank
    private String district;

    @NotBlank
    private String city;

    private String country;

    private String notes;

    public CreateShipmentRequest() {}

    public String getOrderId() { return orderId; }
    public Long getUserId() { return userId; }
    public String getCarrier() { return carrier; }
    public String getRecipientName() { return recipientName; }
    public String getRecipientPhone() { return recipientPhone; }
    public String getAddressLine() { return addressLine; }
    public String getWard() { return ward; }
    public String getDistrict() { return district; }
    public String getCity() { return city; }
    public String getCountry() { return country; }
    public String getNotes() { return notes; }

    public void setOrderId(String orderId) { this.orderId = orderId; }
    public void setUserId(Long userId) { this.userId = userId; }
    public void setCarrier(String carrier) { this.carrier = carrier; }
    public void setRecipientName(String recipientName) { this.recipientName = recipientName; }
    public void setRecipientPhone(String recipientPhone) { this.recipientPhone = recipientPhone; }
    public void setAddressLine(String addressLine) { this.addressLine = addressLine; }
    public void setWard(String ward) { this.ward = ward; }
    public void setDistrict(String district) { this.district = district; }
    public void setCity(String city) { this.city = city; }
    public void setCountry(String country) { this.country = country; }
    public void setNotes(String notes) { this.notes = notes; }
}
