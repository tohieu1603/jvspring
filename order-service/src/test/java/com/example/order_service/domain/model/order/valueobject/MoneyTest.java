package com.example.order_service.domain.model.order.valueobject;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class MoneyTest {

    @Test
    @DisplayName("of: valid positive amount creates Money")
    void of_validAmount_creates() {
        Money m = Money.of(new BigDecimal("100.00"));
        assertThat(m.getValue()).isEqualByComparingTo("100.00");
        assertThat(m.getCurrency()).isEqualTo("VND");
    }

    @Test
    @DisplayName("of: zero amount is allowed")
    void of_zero_allowed() {
        Money m = Money.of(BigDecimal.ZERO);
        assertThat(m.isZero()).isTrue();
    }

    @Test
    @DisplayName("of: negative amount throws IllegalArgumentException")
    void of_negative_throws() {
        assertThatThrownBy(() -> Money.of(new BigDecimal("-0.01")))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    @DisplayName("of: null value throws IllegalArgumentException")
    void of_null_throws() {
        assertThatThrownBy(() -> Money.of(null))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    @DisplayName("add: sums two Money values with same currency")
    void add_sameСurrency_sums() {
        Money a = Money.of(new BigDecimal("100.00"));
        Money b = Money.of(new BigDecimal("50.00"));
        assertThat(a.add(b).getValue()).isEqualByComparingTo("150.00");
    }

    @Test
    @DisplayName("add: different currency throws IllegalArgumentException")
    void add_differentCurrency_throws() {
        Money vnd = Money.of(new BigDecimal("100"), "VND");
        Money usd = Money.of(new BigDecimal("100"), "USD");
        assertThatThrownBy(() -> vnd.add(usd))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    @DisplayName("multiply: scales by integer factor")
    void multiply_factor_scales() {
        Money m = Money.of(new BigDecimal("25.00"));
        assertThat(m.multiply(4).getValue()).isEqualByComparingTo("100.00");
    }

    @Test
    @DisplayName("isGreaterThan: returns true when value exceeds other")
    void isGreaterThan_returnsCorrectly() {
        Money big = Money.of(new BigDecimal("200.00"));
        Money small = Money.of(new BigDecimal("100.00"));
        assertThat(big.isGreaterThan(small)).isTrue();
        assertThat(small.isGreaterThan(big)).isFalse();
    }

    @Test
    @DisplayName("scale: value stored at scale 2")
    void scale_storedAtTwoDecimalPlaces() {
        Money m = Money.of(new BigDecimal("99.999"));
        assertThat(m.getValue().scale()).isEqualTo(2);
    }
}
