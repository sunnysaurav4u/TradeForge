package com.sunny.trading.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "security_audit_archive_export_batches")
public class SecurityAuditArchiveExportBatch {
    @Id
    private UUID exportBatchId;

    @Column(nullable = false)
    private int exportedCount;

    @Column(nullable = false)
    private String filePath;

    @Column(nullable = false)
    private String sinkType;

    @Column(nullable = false)
    private Instant exportedAt;

    protected SecurityAuditArchiveExportBatch() {
    }

    public SecurityAuditArchiveExportBatch(UUID exportBatchId, int exportedCount, String filePath, String sinkType, Instant exportedAt) {
        this.exportBatchId = exportBatchId;
        this.exportedCount = exportedCount;
        this.filePath = filePath;
        this.sinkType = sinkType;
        this.exportedAt = exportedAt;
    }

    public UUID getExportBatchId() {
        return exportBatchId;
    }

    public int getExportedCount() {
        return exportedCount;
    }

    public String getFilePath() {
        return filePath;
    }

    public String getSinkType() {
        return sinkType;
    }

    public Instant getExportedAt() {
        return exportedAt;
    }
}
