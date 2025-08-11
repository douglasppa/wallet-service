package com.douglas.wallet.core.dto;

import java.math.BigDecimal;
import java.util.UUID;

public record TransferResult(
        UUID correlationId,
        UUID fromLedgerEntryId,
        UUID toLedgerEntryId,
        BigDecimal fromFinalBalance,
        BigDecimal toFinalBalance,
        String currency
) {}
