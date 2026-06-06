ALTER TABLE holdings
    ADD COLUMN version BIGINT;

UPDATE holdings
SET version = 0
WHERE version IS NULL;

ALTER TABLE holdings
    ALTER COLUMN version SET NOT NULL;

ALTER TABLE trade_orders
    ADD COLUMN version BIGINT;

UPDATE trade_orders
SET version = 0
WHERE version IS NULL;

ALTER TABLE trade_orders
    ALTER COLUMN version SET NOT NULL;
