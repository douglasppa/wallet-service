package com.douglas.wallet.core.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record BalanceSnapshot(
        UUID walletId,
        BigDecimal amount,
        String currency,
        Instant at
) {}
