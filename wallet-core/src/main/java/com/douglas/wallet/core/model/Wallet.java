package com.douglas.wallet.core.model;

import com.douglas.wallet.core.exception.CurrencyMismatchException;
import com.douglas.wallet.core.exception.InsufficientFundsException;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

public final class Wallet {

    private final UUID id;
    private final UUID ownerId;
    private final String currency;
    private BigDecimal balance;
    private long version;
    private final Instant createdAt;
    private Instant updatedAt;

    private Wallet(UUID id, UUID ownerId, String currency, BigDecimal balance, long version, Instant createdAt, Instant updatedAt) {
        this.id = (id == null) ? UUID.randomUUID() : id;
        this.ownerId = Objects.requireNonNull(ownerId, "ownerId is required");
        if (currency == null || currency.isBlank()) throw new IllegalArgumentException("currency is required");
        this.currency = currency.toUpperCase();
        this.balance = normalize(balance);
        if (this.balance.signum() < 0) throw new IllegalArgumentException("initial balance cannot be negative");
        this.version = Math.max(0, version);
        this.createdAt = (createdAt == null) ? Instant.now() : createdAt;
        this.updatedAt = (updatedAt == null) ? this.createdAt : updatedAt;
    }

    public static Wallet create(UUID ownerId, String currency) {
        return new Wallet(null, ownerId, currency, new BigDecimal("0.00"), 0, Instant.now(), Instant.now());
    }

    public void deposit(Money amount) {
        requireCurrency(amount);
        if (amount.isZeroOrNegative()) throw new IllegalArgumentException("deposit amount must be > 0");
        this.balance = normalize(this.balance.add(amount.amount()));
        touch();
    }

    public void withdraw(Money amount) {
        requireCurrency(amount);
        if (amount.isZeroOrNegative()) throw new IllegalArgumentException("withdraw amount must be > 0");
        if (this.balance.compareTo(amount.amount()) < 0) {
            throw new InsufficientFundsException(this.id, amount.amount(), this.balance);
        }
        this.balance = normalize(this.balance.subtract(amount.amount()));
        touch();
    }

    private void requireCurrency(Money money) {
        if (!this.currency.equals(money.currency())) {
            throw new CurrencyMismatchException(this.currency, money.currency());
        }
    }

    private static BigDecimal normalize(BigDecimal v) {
        return v.setScale(Money.SCALE);
    }

    private void touch() { this.updatedAt = Instant.now(); }

    public UUID getId() { return id; }
    public UUID getOwnerId() { return ownerId; }
    public String getCurrency() { return currency; }
    public BigDecimal getBalance() { return balance; }
    public long getVersion() { return version; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }

    public void setVersion(long version) { this.version = version; }

    /**
     * Factory for reconstituting a Wallet from persistence.
     * Keeps invariants and timestamps coming from the database.
     */
    public static Wallet reconstitute(
            java.util.UUID id,
            java.util.UUID ownerId,
            String currency,
            java.math.BigDecimal balance,
            long version,
            java.time.Instant createdAt,
            java.time.Instant updatedAt
    ) {
        return new Wallet(id, ownerId, currency, balance, version, createdAt, updatedAt);
    }
}
