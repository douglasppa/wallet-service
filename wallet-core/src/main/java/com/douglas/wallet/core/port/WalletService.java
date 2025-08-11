package com.douglas.wallet.core.port;

import com.douglas.wallet.core.dto.BalanceSnapshot;
import com.douglas.wallet.core.model.LedgerEntry;
import com.douglas.wallet.core.model.Money;
import com.douglas.wallet.core.model.Wallet;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;

public interface WalletService {

    Wallet createWallet(UUID ownerId, String currency);

    BalanceSnapshot getCurrentBalance(UUID walletId);

    BalanceSnapshot getBalanceAt(UUID walletId, Instant at);

    LedgerEntry deposit(UUID walletId, Money amount, String idempotencyKey, Map<String, Object> metadata);

    LedgerEntry withdraw(UUID walletId, Money amount, String idempotencyKey, Map<String, Object> metadata);
}
