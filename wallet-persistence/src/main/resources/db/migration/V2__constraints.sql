-- Enforce one wallet per user
ALTER TABLE wallet
    ADD CONSTRAINT uq_wallet_owner UNIQUE (owner_id);

-- Enforce positive amounts on ledger (we interpret direction by type)
ALTER TABLE ledger_entry
    ADD CONSTRAINT ck_ledger_amount_positive CHECK (amount > 0);
