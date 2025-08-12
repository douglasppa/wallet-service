package com.douglas.wallet.api.dto;

import java.math.BigDecimal;
import java.util.UUID;

public record TransferResponse(
        UUID correlationId,
        UUID fromLedgerEntryId,
        UUID toLedgerEntryId,
        BigDecimal fromFinalBalance,
        BigDecimal toFinalBalance,
        String currency
) { }
