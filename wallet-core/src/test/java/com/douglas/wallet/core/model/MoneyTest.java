package com.douglas.wallet.core.model;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class MoneyTest {

    @Test
    void of_normalizesScaleToTwo_andRejectsMoreFractions() {
        Money m = Money.of("BRL", new BigDecimal("10.50"));
        assertThat(m.amount()).isEqualByComparingTo("10.50");
        assertThat(m.currency()).isEqualTo("BRL");

        assertThatThrownBy(() -> Money.of("BRL", new BigDecimal("1.239")))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("at most 2 decimal");
    }

    @Test
    void comparable_ordersByAmount_sameCurrencyRequired() {
        Money a = Money.of("USD", new BigDecimal("1.00"));
        Money b = Money.of("USD", new BigDecimal("2.00"));

        assertThat(a.compareTo(b)).isLessThan(0);
        assertThat(b.compareTo(a)).isGreaterThan(0);
    }

    @Test
    void signumAndZeroChecks() {
        assertThat(Money.of("EUR", new BigDecimal("0.00")).signum()).isZero();
        assertThat(Money.of("EUR", new BigDecimal("0.01")).isZeroOrNegative()).isFalse();
        assertThat(Money.of("EUR", new BigDecimal("-0.01")).isZeroOrNegative()).isTrue();
    }
}
