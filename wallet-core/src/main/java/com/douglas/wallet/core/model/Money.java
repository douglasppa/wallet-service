package com.douglas.wallet.core.model;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Objects;

public record Money(BigDecimal amount, String currency) implements Comparable<Money> {

    public static final int SCALE = 2;

    public Money {
        if (amount == null) throw new IllegalArgumentException("amount is required");
        if (currency == null || currency.isBlank()) throw new IllegalArgumentException("currency is required");
        currency = currency.toUpperCase();
        amount = normalize(amount);
    }

    public static Money of(String currency, BigDecimal amount) {
        return new Money(amount, currency);
    }

    public Money add(Money other) {
        requireSameCurrency(other);
        return new Money(this.amount.add(other.amount), this.currency);
    }

    public Money subtract(Money other) {
        requireSameCurrency(other);
        return new Money(this.amount.subtract(other.amount), this.currency);
    }

    public Money negate() {
        return new Money(this.amount.negate(), this.currency);
    }

    public int signum() {
        return this.amount.signum();
    }

    public boolean isNegative() {
        return this.amount.signum() < 0;
    }

    public boolean isZeroOrNegative() {
        return this.amount.signum() <= 0;
    }

    @Override
    public int compareTo(Money o) {
        requireSameCurrency(o);
        return this.amount.compareTo(o.amount);
    }

    private void requireSameCurrency(Money other) {
        Objects.requireNonNull(other, "money is required");
        if (!this.currency.equals(other.currency)) {
            throw new IllegalArgumentException("Currency mismatch: %s vs %s".formatted(this.currency, other.currency));
        }
    }

    private static BigDecimal normalize(BigDecimal value) {
        try {
            return value.setScale(SCALE, RoundingMode.UNNECESSARY);
        } catch (ArithmeticException ex) {
            throw new IllegalArgumentException("Amount must have at most %d decimal places".formatted(SCALE), ex);
        }
    }
}
