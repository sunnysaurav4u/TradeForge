CREATE TABLE security_audit_archive_export_batches (
    export_batch_id UUID PRIMARY KEY,
    exported_count INTEGER NOT NULL,
    file_path VARCHAR(2000) NOT NULL,
    sink_type VARCHAR(255) NOT NULL,
    exported_at TIMESTAMPTZ NOT NULL
);
