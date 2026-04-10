package com.example.user_profile_service.dto;

import lombok.Builder;
import lombok.Getter;

import java.time.Instant;

@Getter
@Builder
public class AddressDTO {
    private Long id;
    private Long userId;
    private String label;
    private String recipientName;
    private String phone;
    private String street;
    private String ward;
    private String district;
    private String city;
    private String country;
    private String postalCode;
    private boolean isDefault;
    private Instant createdAt;
    private Instant updatedAt;
}
