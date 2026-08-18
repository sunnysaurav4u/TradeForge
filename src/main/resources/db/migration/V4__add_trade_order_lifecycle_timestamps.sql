ALTER TABLE trade_orders
    ADD COLUMN updated_at TIMESTAMP WITH TIME ZONE;

ALTER TABLE trade_orders
    ADD COLUMN cancelled_at TIMESTAMP WITH TIME ZONE;

UPDATE trade_orders
SET updated_at = created_at
WHERE updated_at IS NULL;

ALTER TABLE trade_orders
    ALTER COLUMN updated_at SET NOT NULL;
