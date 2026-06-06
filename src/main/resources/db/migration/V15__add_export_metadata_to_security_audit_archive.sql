ALTER TABLE security_audit_event_archive
    ADD COLUMN exported_at TIMESTAMPTZ,
    ADD COLUMN export_batch_id UUID;
