package com.example.order_service.domain.model.order.valueobject;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ShippingAddressTest {

    @Test
    @DisplayName("of: creates with all fields")
    void of_allFields_creates() {
        ShippingAddress sa = ShippingAddress.of("123 Main St", "Ward 1", "District 1", "HCM", "Vietnam", "70000");
        assertThat(sa.getStreet()).isEqualTo("123 Main St");
        assertThat(sa.getCity()).isEqualTo("HCM");
        assertThat(sa.getPostalCode()).isEqualTo("70000");
    }

    @Test
    @DisplayName("of: blank street throws IllegalArgumentException")
    void of_blankStreet_throws() {
        assertThatThrownBy(() -> ShippingAddress.of("", "W", "D", "HCM", "VN", null))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    @DisplayName("of: blank city throws IllegalArgumentException")
    void of_blankCity_throws() {
        assertThatThrownBy(() -> ShippingAddress.of("123 Main", "W", "D", "", "VN", null))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    @DisplayName("toFullLine: joins non-blank parts with comma-space")
    void toFullLine_joinsParts() {
        ShippingAddress sa = ShippingAddress.of("123 Main St", "Ward 1", "District 1", "HCM", "Vietnam", null);
        assertThat(sa.toFullLine()).isEqualTo("123 Main St, Ward 1, District 1, HCM, Vietnam");
    }

    @Test
    @DisplayName("toFullLine: skips null/blank optional parts")
    void toFullLine_skipsNullParts() {
        ShippingAddress sa = ShippingAddress.of("456 Oak Ave", null, null, "Hanoi", null, null);
        assertThat(sa.toFullLine()).isEqualTo("456 Oak Ave, Hanoi");
    }

    @Test
    @DisplayName("equals: same fields produce equal objects")
    void equals_sameFields_equal() {
        ShippingAddress a = ShippingAddress.of("123 Main", "W1", "D1", "HCM", "VN", "700");
        ShippingAddress b = ShippingAddress.of("123 Main", "W1", "D1", "HCM", "VN", "700");
        assertThat(a).isEqualTo(b);
    }
}
