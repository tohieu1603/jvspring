package com.example.order_service.domain.model.order.valueobject;

import lombok.Value;

@Value
public class ShippingAddress {

    String street;
    String ward;
    String district;
    String city;
    String country;
    String postalCode;

    private ShippingAddress(String street, String ward, String district,
                            String city, String country, String postalCode) {
        if (street == null || street.isBlank()) {
            throw new IllegalArgumentException("ShippingAddress street cannot be null or blank");
        }
        if (city == null || city.isBlank()) {
            throw new IllegalArgumentException("ShippingAddress city cannot be null or blank");
        }
        this.street = street;
        this.ward = ward;
        this.district = district;
        this.city = city;
        this.country = country;
        this.postalCode = postalCode;
    }

    public static ShippingAddress of(String street, String ward, String district,
                                     String city, String country, String postalCode) {
        return new ShippingAddress(street, ward, district, city, country, postalCode);
    }

    public String toFullLine() {
        StringBuilder sb = new StringBuilder();
        if (street != null && !street.isBlank()) sb.append(street);
        appendPart(sb, ward);
        appendPart(sb, district);
        appendPart(sb, city);
        appendPart(sb, country);
        return sb.toString();
    }

    private static void appendPart(StringBuilder sb, String part) {
        if (part == null || part.isBlank()) return;
        if (sb.length() > 0) sb.append(", ");
        sb.append(part);
    }
}
