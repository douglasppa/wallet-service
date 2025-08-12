package com.douglas.wallet.api.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record BalanceResponse(
        UUID walletId,
        BigDecimal amount,
        String currency,
        Instant at
) { }
