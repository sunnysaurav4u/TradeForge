CREATE TABLE user_accounts (
    user_id VARCHAR(255) PRIMARY KEY,
    email VARCHAR(255) NOT NULL,
    full_name VARCHAR(255) NOT NULL,
    password_hash VARCHAR(255) NOT NULL,
    role VARCHAR(50) NOT NULL
);

CREATE TABLE instruments (
    symbol VARCHAR(255) PRIMARY KEY,
    name VARCHAR(255) NOT NULL,
    asset_type VARCHAR(50) NOT NULL,
    exchange VARCHAR(255) NOT NULL
);

CREATE TABLE market_prices (
    symbol VARCHAR(255) PRIMARY KEY,
    last_traded_price NUMERIC(19, 4) NOT NULL,
    day_high NUMERIC(19, 4) NOT NULL,
    day_low NUMERIC(19, 4) NOT NULL,
    volume BIGINT NOT NULL,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL
);

CREATE TABLE holdings (
    holding_id UUID PRIMARY KEY,
    user_id VARCHAR(255) NOT NULL,
    symbol VARCHAR(255) NOT NULL,
    quantity BIGINT NOT NULL,
    average_price NUMERIC(19, 4) NOT NULL,
    CONSTRAINT uk_holdings_user_symbol UNIQUE (user_id, symbol)
);

CREATE INDEX idx_holdings_user_id ON holdings (user_id);

CREATE TABLE trade_orders (
    order_id UUID PRIMARY KEY,
    user_id VARCHAR(255) NOT NULL,
    symbol VARCHAR(255) NOT NULL,
    side VARCHAR(20) NOT NULL,
    order_type VARCHAR(20) NOT NULL,
    quantity BIGINT NOT NULL,
    limit_price NUMERIC(19, 4),
    executed_price NUMERIC(19, 4),
    status VARCHAR(50) NOT NULL,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL
);

CREATE INDEX idx_trade_orders_user_id_created_at ON trade_orders (user_id, created_at DESC);

CREATE TABLE price_alerts (
    alert_id UUID PRIMARY KEY,
    user_id VARCHAR(255) NOT NULL,
    symbol VARCHAR(255) NOT NULL,
    condition VARCHAR(20) NOT NULL,
    trigger_price NUMERIC(19, 4) NOT NULL,
    active BOOLEAN NOT NULL,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL
);

CREATE INDEX idx_price_alerts_user_id ON price_alerts (user_id);
CREATE INDEX idx_price_alerts_symbol_active ON price_alerts (symbol, active);

CREATE TABLE trade_notifications (
    notification_id UUID PRIMARY KEY,
    user_id VARCHAR(255) NOT NULL,
    symbol VARCHAR(255) NOT NULL,
    message VARCHAR(1000) NOT NULL,
    status VARCHAR(50) NOT NULL,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL
);

CREATE INDEX idx_trade_notifications_user_id_created_at ON trade_notifications (user_id, created_at DESC);
