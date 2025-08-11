package com.douglas.wallet.persistence.mapper;

import com.douglas.wallet.core.model.Wallet;
import com.douglas.wallet.persistence.entity.WalletEntity;

import java.util.Objects;

public final class WalletMapper {

    private WalletMapper() {}

    public static Wallet toDomain(WalletEntity e) {
        Objects.requireNonNull(e, "entity");
        return Wallet.reconstitute(
                e.getId(),
                e.getOwnerId(),
                e.getCurrency(),
                e.getBalance(),
                e.getVersion(),
                e.getCreatedAt(),
                e.getUpdatedAt()
        );
    }

    public static WalletEntity toEntity(Wallet w) {
        Objects.requireNonNull(w, "wallet");
        var e = new WalletEntity();
        e.setId(w.getId());
        e.setOwnerId(w.getOwnerId());
        e.setCurrency(w.getCurrency());
        e.setBalance(w.getBalance());
        e.setVersion(w.getVersion());
        e.setCreatedAt(w.getCreatedAt());
        e.setUpdatedAt(w.getUpdatedAt());
        return e;
    }
}
