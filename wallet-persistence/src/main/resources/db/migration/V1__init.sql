CREATE TABLE IF NOT EXISTS wallet (
  id UUID PRIMARY KEY,
  owner_id UUID NOT NULL,
  currency CHAR(3) NOT NULL DEFAULT 'BRL',
  balance NUMERIC(20,2) NOT NULL DEFAULT 0,
  version BIGINT NOT NULL DEFAULT 0,
  created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
  updated_at TIMESTAMPTZ NOT NULL DEFAULT now()
);
CREATE INDEX IF NOT EXISTS idx_wallet_owner ON wallet(owner_id);

CREATE TABLE IF NOT EXISTS ledger_entry (
  id UUID PRIMARY KEY,
  wallet_id UUID NOT NULL REFERENCES wallet(id),
  type VARCHAR(32) NOT NULL,
  amount NUMERIC(20,2) NOT NULL,
  correlation_id UUID,
  idempotency_key VARCHAR(128) NOT NULL,
  metadata JSONB,
  created_at TIMESTAMPTZ NOT NULL DEFAULT now()
);
CREATE UNIQUE INDEX IF NOT EXISTS uq_ledger_idempotency ON ledger_entry(idempotency_key);
CREATE INDEX IF NOT EXISTS idx_ledger_wallet_created_at ON ledger_entry(wallet_id, created_at);
CREATE INDEX IF NOT EXISTS idx_ledger_correlation ON ledger_entry(correlation_id);
