package com.douglas.wallet.core.exception;

public class CurrencyMismatchException extends DomainException {
    public CurrencyMismatchException(String expected, String actual) {
        super("Currency mismatch: expected %s, got %s".formatted(expected, actual));
    }
}
