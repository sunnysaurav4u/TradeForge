CREATE TABLE security_audit_events (
    audit_event_id UUID PRIMARY KEY,
    actor_user_id VARCHAR(255),
    subject_user_id VARCHAR(255),
    event_type VARCHAR(255) NOT NULL,
    details VARCHAR(2000) NOT NULL,
    created_at TIMESTAMPTZ NOT NULL
);

CREATE INDEX idx_security_audit_events_subject_user_id_created_at
    ON security_audit_events (subject_user_id, created_at DESC);
