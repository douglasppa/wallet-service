package com.douglas.wallet.core.model;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class WalletTest {

    @Test
    void reconstitute_setsAllFields() {
        UUID id = UUID.randomUUID();
        UUID ownerId = UUID.randomUUID();
        String currency = "BRL";
        BigDecimal balance = new BigDecimal("123.45");
        long version = 7L;
        Instant createdAt = Instant.parse("2025-01-01T00:00:00Z");
        Instant updatedAt = Instant.parse("2025-01-02T00:00:00Z");

        Wallet w = Wallet.reconstitute(id, ownerId, currency, balance, version, createdAt, updatedAt);

        assertThat(w.getId()).isEqualTo(id);
        assertThat(w.getOwnerId()).isEqualTo(ownerId);
        assertThat(w.getCurrency()).isEqualTo(currency);
        assertThat(w.getBalance()).isEqualByComparingTo("123.45");
        assertThat(w.getVersion()).isEqualTo(version);
        assertThat(w.getCreatedAt()).isEqualTo(createdAt);
        assertThat(w.getUpdatedAt()).isEqualTo(updatedAt);
    }

    @Test
    void reconstitute_allowsZeroBalance_andZeroVersion() {
        UUID id = UUID.randomUUID();
        UUID ownerId = UUID.randomUUID();
        Instant now = Instant.parse("2025-01-10T00:00:00Z");

        Wallet w = Wallet.reconstitute(id, ownerId, "USD", new BigDecimal("0.00"), 0L, now, now);

        assertThat(w.getBalance()).isEqualByComparingTo("0.00");
        assertThat(w.getVersion()).isZero();
    }
}
