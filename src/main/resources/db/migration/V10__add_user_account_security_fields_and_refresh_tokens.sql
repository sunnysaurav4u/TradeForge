ALTER TABLE user_accounts
    ADD COLUMN enabled BOOLEAN;

UPDATE user_accounts
SET enabled = TRUE
WHERE enabled IS NULL;

ALTER TABLE user_accounts
    ALTER COLUMN enabled SET NOT NULL;

ALTER TABLE user_accounts
    ADD COLUMN locked BOOLEAN;

UPDATE user_accounts
SET locked = FALSE
WHERE locked IS NULL;

ALTER TABLE user_accounts
    ALTER COLUMN locked SET NOT NULL;

ALTER TABLE user_accounts
    ADD COLUMN failed_login_attempts INTEGER;

UPDATE user_accounts
SET failed_login_attempts = 0
WHERE failed_login_attempts IS NULL;

ALTER TABLE user_accounts
    ALTER COLUMN failed_login_attempts SET NOT NULL;

CREATE TABLE refresh_tokens (
    refresh_token_id UUID PRIMARY KEY,
    user_id VARCHAR(255) NOT NULL,
    token_hash VARCHAR(128) NOT NULL UNIQUE,
    expires_at TIMESTAMP WITH TIME ZONE NOT NULL,
    revoked_at TIMESTAMP WITH TIME ZONE,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL
);

CREATE INDEX idx_refresh_tokens_user_id_created_at ON refresh_tokens (user_id, created_at DESC);
