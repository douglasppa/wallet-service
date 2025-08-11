package com.douglas.wallet.core.model;

import java.time.Instant;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

public final class LedgerEntry {

    private final UUID id;
    private final UUID walletId;
    private final LedgerEntryType type;
    private final Money amount;
    private final UUID correlationId;
    private final String idempotencyKey;
    private final Map<String, Object> metadata;
    private final Instant createdAt;

    private LedgerEntry(Builder b) {
        this.id = Objects.requireNonNullElseGet(b.id, UUID::randomUUID);
        this.walletId = Objects.requireNonNull(b.walletId, "walletId is required");
        this.type = Objects.requireNonNull(b.type, "type is required");
        this.amount = Objects.requireNonNull(b.amount, "amount is required");
        if (this.amount.isZeroOrNegative()) {
            throw new IllegalArgumentException("amount must be > 0 for ledger entry");
        }
        this.correlationId = b.correlationId;
        this.idempotencyKey = Objects.requireNonNull(b.idempotencyKey, "idempotencyKey is required");
        this.metadata = b.metadata == null ? Map.of() : Map.copyOf(b.metadata);
        this.createdAt = Objects.requireNonNullElseGet(b.createdAt, Instant::now);
    }

    public static Builder builder() { return new Builder(); }

    public static final class Builder {
        private UUID id;
        private UUID walletId;
        private LedgerEntryType type;
        private Money amount; // sempre positivo
        private UUID correlationId;
        private String idempotencyKey;
        private Map<String, Object> metadata;
        private Instant createdAt;

        public Builder id(UUID id) { this.id = id; return this; }
        public Builder walletId(UUID walletId) { this.walletId = walletId; return this; }
        public Builder type(LedgerEntryType type) { this.type = type; return this; }
        public Builder amount(Money amount) { this.amount = amount; return this; }
        public Builder correlationId(UUID correlationId) { this.correlationId = correlationId; return this; }
        public Builder idempotencyKey(String idempotencyKey) { this.idempotencyKey = idempotencyKey; return this; }
        public Builder metadata(Map<String, Object> metadata) { this.metadata = metadata; return this; }
        public Builder createdAt(Instant createdAt) { this.createdAt = createdAt; return this; }

        public LedgerEntry build() { return new LedgerEntry(this); }
    }

    public UUID id() { return id; }
    public UUID walletId() { return walletId; }
    public LedgerEntryType type() { return type; }
    public Money amount() { return amount; }
    public UUID correlationId() { return correlationId; }
    public String idempotencyKey() { return idempotencyKey; }
    public Map<String, Object> metadata() { return metadata; }
    public Instant createdAt() { return createdAt; }
}
