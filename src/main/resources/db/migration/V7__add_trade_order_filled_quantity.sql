ALTER TABLE trade_orders
    ADD COLUMN filled_quantity BIGINT;

UPDATE trade_orders
SET filled_quantity = 0
WHERE filled_quantity IS NULL;

ALTER TABLE trade_orders
    ALTER COLUMN filled_quantity SET NOT NULL;
