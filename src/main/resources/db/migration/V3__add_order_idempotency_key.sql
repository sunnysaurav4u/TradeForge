ALTER TABLE trade_orders
    ADD COLUMN idempotency_key VARCHAR(120);

UPDATE trade_orders
SET idempotency_key = order_id::TEXT
WHERE idempotency_key IS NULL;

ALTER TABLE trade_orders
    ALTER COLUMN idempotency_key SET NOT NULL;

ALTER TABLE trade_orders
    ADD CONSTRAINT uk_trade_orders_user_id_idempotency_key UNIQUE (user_id, idempotency_key);
