package com.douglas.wallet.api.mapper;

import com.douglas.wallet.api.dto.BalanceResponse;
import com.douglas.wallet.api.dto.LedgerEntryResponse;
import com.douglas.wallet.api.dto.WalletResponse;
import com.douglas.wallet.core.dto.BalanceSnapshot;
import com.douglas.wallet.core.model.LedgerEntry;
import com.douglas.wallet.core.model.Money;
import com.douglas.wallet.core.model.Wallet;

import java.math.BigDecimal;

public final class ApiMappers {
    private ApiMappers() {}

    public static Money toMoney(String currency, BigDecimal amount) {
        return Money.of(currency, amount);
    }

    public static WalletResponse toWalletResponse(Wallet w) {
        return new WalletResponse(
                w.getId(),
                w.getOwnerId(),
                w.getCurrency(),
                w.getBalance(),
                w.getCreatedAt(),
                w.getUpdatedAt()
        );
    }

    public static BalanceResponse toBalanceResponse(BalanceSnapshot s) {
        return new BalanceResponse(s.walletId(), s.amount(), s.currency(), s.at());
    }

    public static LedgerEntryResponse toLedgerEntryResponse(LedgerEntry e) {
        return new LedgerEntryResponse(
                e.id(),
                e.walletId(),
                e.type().name(),
                e.amount().amount(),
                e.amount().currency(),
                e.correlationId(),
                e.idempotencyKey(),
                e.metadata(),
                e.createdAt()
        );
    }
}
