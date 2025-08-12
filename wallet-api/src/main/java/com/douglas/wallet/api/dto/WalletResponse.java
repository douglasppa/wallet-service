package com.douglas.wallet.api.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record WalletResponse(
        UUID id,
        UUID ownerId,
        String currency,
        BigDecimal balance,
        Instant createdAt,
        Instant updatedAt
) { }
