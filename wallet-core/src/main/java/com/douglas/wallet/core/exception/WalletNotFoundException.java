package com.douglas.wallet.core.exception;

import java.util.UUID;

public class WalletNotFoundException extends DomainException {
    public WalletNotFoundException(UUID walletId) {
        super("Wallet not found: " + walletId);
    }
}
