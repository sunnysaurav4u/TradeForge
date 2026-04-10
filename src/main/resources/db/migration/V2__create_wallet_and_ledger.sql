CREATE TABLE wallets (
    user_id VARCHAR(255) PRIMARY KEY,
    available_cash NUMERIC(19, 4) NOT NULL,
    version BIGINT NOT NULL
);

CREATE TABLE ledger_entries (
    ledger_entry_id UUID PRIMARY KEY,
    user_id VARCHAR(255) NOT NULL,
    type VARCHAR(50) NOT NULL,
    amount NUMERIC(19, 4) NOT NULL,
    balance_after NUMERIC(19, 4) NOT NULL,
    reference_id UUID,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL
);

CREATE INDEX idx_ledger_entries_user_id_created_at ON ledger_entries (user_id, created_at DESC);
