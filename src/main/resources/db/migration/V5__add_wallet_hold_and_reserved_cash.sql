ALTER TABLE wallets
    ADD COLUMN held_cash NUMERIC(19, 4);

UPDATE wallets
SET held_cash = 0
WHERE held_cash IS NULL;

ALTER TABLE wallets
    ALTER COLUMN held_cash SET NOT NULL;

ALTER TABLE trade_orders
    ADD COLUMN reserved_cash NUMERIC(19, 4);
