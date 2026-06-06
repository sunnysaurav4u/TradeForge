CREATE TABLE security_audit_event_archive (
    archive_event_id UUID PRIMARY KEY,
    original_audit_event_id UUID NOT NULL,
    actor_user_id VARCHAR(255),
    subject_user_id VARCHAR(255),
    event_type VARCHAR(255) NOT NULL,
    details VARCHAR(2000) NOT NULL,
    created_at TIMESTAMPTZ NOT NULL,
    ip_address VARCHAR(255),
    user_agent VARCHAR(1000),
    archived_at TIMESTAMPTZ NOT NULL
);

CREATE INDEX idx_security_audit_event_archive_subject_user_id_archived_at
    ON security_audit_event_archive (subject_user_id, archived_at DESC);
