package com.douglas.wallet.api.mapper;

import com.douglas.wallet.api.dto.BalanceResponse;
import com.douglas.wallet.api.dto.LedgerEntryResponse;
import com.douglas.wallet.api.dto.WalletResponse;
import com.douglas.wallet.core.dto.BalanceSnapshot;
import com.douglas.wallet.core.model.LedgerEntry;
import com.douglas.wallet.core.model.LedgerEntryType;
import com.douglas.wallet.core.model.Money;
import com.douglas.wallet.core.model.Wallet;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class ApiMappersTest {

    @Test
    void toWalletResponse_mapsAllFields() {
        UUID id = UUID.randomUUID();
        UUID ownerId = UUID.randomUUID();
        Instant now = Instant.parse("2025-01-01T00:00:00Z");

        Wallet domain = Wallet.reconstitute(id, ownerId, "BRL", new BigDecimal("42.00"), 3L, now, now);

        WalletResponse dto = ApiMappers.toWalletResponse(domain);

        assertThat(dto.id()).isEqualTo(id);
        assertThat(dto.ownerId()).isEqualTo(ownerId);
        assertThat(dto.currency()).isEqualTo("BRL");
        assertThat(dto.balance()).isEqualByComparingTo("42.00");
        assertThat(dto.createdAt()).isEqualTo(now);
        assertThat(dto.updatedAt()).isEqualTo(now);
    }

    @Test
    void toBalanceResponse_mapsFields() {
        UUID id = UUID.randomUUID();
        Instant at = Instant.parse("2025-08-11T18:08:00Z");
        BalanceSnapshot snap = new BalanceSnapshot(id, new BigDecimal("12.34"), "USD", at);

        BalanceResponse dto = ApiMappers.toBalanceResponse(snap);

        assertThat(dto.walletId()).isEqualTo(id);
        assertThat(dto.amount()).isEqualByComparingTo("12.34");
        assertThat(dto.currency()).isEqualTo("USD");
        assertThat(dto.at()).isEqualTo(at);
    }

    @Test
    void toLedgerEntryResponse_mapsFields() {
        UUID walletId = UUID.randomUUID();
        Money m = Money.of("EUR", new BigDecimal("9.99"));
        Instant t = Instant.parse("2025-01-02T03:04:05Z");

        LedgerEntry entry = LedgerEntry.builder()
                .id(UUID.randomUUID())
                .walletId(walletId)
                .type(LedgerEntryType.DEPOSIT)
                .amount(m)
                .idempotencyKey("K123")
                .metadata(Map.of("k", "v"))
                .createdAt(t)
                .build();

        LedgerEntryResponse dto = ApiMappers.toLedgerEntryResponse(entry);

        assertThat(dto.walletId()).isEqualTo(walletId);
        assertThat(dto.type()).isEqualTo("DEPOSIT");
        assertThat(dto.amount()).isEqualByComparingTo("9.99");
        assertThat(dto.currency()).isEqualTo("EUR");
        assertThat(dto.metadata()).containsEntry("k", "v");
        assertThat(dto.createdAt()).isEqualTo(t);
    }

    @Test
    void toMoney_normalizesScale() {
        var m = ApiMappers.toMoney("BRL", new BigDecimal("10.50"));
        assertThat(m.currency()).isEqualTo("BRL");
        assertThat(m.amount()).isEqualByComparingTo("10.50");
    }
}
