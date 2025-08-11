package com.douglas.wallet.core.exception;

import java.math.BigDecimal;
import java.util.UUID;

public class InsufficientFundsException extends DomainException {
    public InsufficientFundsException(UUID walletId, BigDecimal requested, BigDecimal available) {
        super("Insufficient funds in wallet %s: requested %s, available %s".formatted(walletId, requested, available));
    }
}
