package com.douglas.wallet.core.exception;

public class IdempotencyConflictException extends DomainException {
    public IdempotencyConflictException(String key) {
        super("Idempotency key already used: " + key);
    }
}
