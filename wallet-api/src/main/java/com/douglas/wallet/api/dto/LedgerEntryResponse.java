package com.douglas.wallet.api.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Map;
import java.util.UUID;

public record LedgerEntryResponse(
        UUID id,
        UUID walletId,
        String type,
        BigDecimal amount,
        String currency,
        UUID correlationId,
        String idempotencyKey,
        Map<String, Object> metadata,
        Instant createdAt
) { }
