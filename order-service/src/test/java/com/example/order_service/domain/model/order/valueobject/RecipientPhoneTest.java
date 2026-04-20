package com.example.order_service.domain.model.order.valueobject;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class RecipientPhoneTest {

    @ParameterizedTest
    @ValueSource(strings = {"0901234567", "0321234567", "0561234567", "0761234567", "0811234567", "0981234567", "+84901234567"})
    @DisplayName("of: valid VN phone numbers are accepted")
    void of_validPhones_accepted(String phone) {
        RecipientPhone rp = RecipientPhone.of(phone);
        assertThat(rp.getValue()).isEqualTo(phone);
    }

    @ParameterizedTest
    @ValueSource(strings = {"01234567890", "123456789", "090123456", "+1234567890", "abcdefghij", "", "  "})
    @DisplayName("of: invalid phone numbers throw IllegalArgumentException")
    void of_invalidPhones_throws(String phone) {
        assertThatThrownBy(() -> RecipientPhone.of(phone))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
