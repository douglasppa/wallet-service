package com.douglas.wallet.persistence.mapper;

import com.douglas.wallet.core.model.LedgerEntry;
import com.douglas.wallet.core.model.Money;
import com.douglas.wallet.persistence.entity.LedgerEntryEntity;
import com.douglas.wallet.persistence.entity.WalletEntity;

import java.util.Objects;

public final class LedgerEntryMapper {

    private LedgerEntryMapper() {}

    public static LedgerEntry toDomain(LedgerEntryEntity e) {
        Objects.requireNonNull(e, "entity");
        var money = Money.of(e.getWallet().getCurrency(), e.getAmount());
        return LedgerEntry.builder()
                .id(e.getId())
                .walletId(e.getWallet().getId())
                .type(e.getType())
                .amount(money)
                .correlationId(e.getCorrelationId())
                .idempotencyKey(e.getIdempotencyKey())
                .metadata(e.getMetadata())
                .createdAt(e.getCreatedAt())
                .build();
    }

    public static LedgerEntryEntity toEntity(LedgerEntry d, WalletEntity walletEntity) {
        Objects.requireNonNull(d, "domain");
        Objects.requireNonNull(walletEntity, "walletEntity");
        var e = new LedgerEntryEntity();
        e.setId(d.id());
        e.setWallet(walletEntity);
        e.setType(d.type());
        e.setAmount(d.amount().amount());
        e.setCorrelationId(d.correlationId());
        e.setIdempotencyKey(d.idempotencyKey());
        e.setMetadata(d.metadata());
        e.setCreatedAt(d.createdAt());
        return e;
    }
}
