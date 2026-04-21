ALTER TABLE holdings
    ADD COLUMN realized_pnl NUMERIC(19, 4);

UPDATE holdings
SET realized_pnl = 0
WHERE realized_pnl IS NULL;

ALTER TABLE holdings
    ALTER COLUMN realized_pnl SET NOT NULL;
