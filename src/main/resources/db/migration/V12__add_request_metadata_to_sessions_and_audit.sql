ALTER TABLE refresh_tokens
    ADD COLUMN created_ip_address VARCHAR(255),
    ADD COLUMN created_user_agent VARCHAR(1000);

ALTER TABLE security_audit_events
    ADD COLUMN ip_address VARCHAR(255),
    ADD COLUMN user_agent VARCHAR(1000);
