package com.example.order_service.domain.model.order.valueobject;

import lombok.Value;

import java.util.regex.Pattern;

@Value
public class RecipientPhone {

    private static final Pattern VN_PHONE_PATTERN = Pattern.compile(
            "^(0|\\+84)(3[2-9]|5[25689]|7[06-9]|8[1-9]|9[0-9])\\d{7}$"
    );

    String value;

    private RecipientPhone(String value) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("RecipientPhone cannot be null or blank");
        }
        if (!VN_PHONE_PATTERN.matcher(value).matches()) {
            throw new IllegalArgumentException("Invalid Vietnamese phone number: " + value);
        }
        this.value = value;
    }

    public static RecipientPhone of(String value) {
        return new RecipientPhone(value);
    }
}
