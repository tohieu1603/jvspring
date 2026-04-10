package com.example.user_profile_service.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
public class AddressRequest {

    private String label;

    @NotBlank(message = "Recipient name must not be blank")
    private String recipientName;

    @NotBlank(message = "Phone must not be blank")
    private String phone;

    @NotBlank(message = "Street must not be blank")
    private String street;

    private String ward;

    @NotBlank(message = "District must not be blank")
    private String district;

    @NotBlank(message = "City must not be blank")
    private String city;

    private String country;
    private String postalCode;
}
