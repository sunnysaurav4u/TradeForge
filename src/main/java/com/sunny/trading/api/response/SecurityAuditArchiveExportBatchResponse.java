package com.sunny.trading.api.response;

import com.sunny.trading.domain.SecurityAuditArchiveExportBatch;

import java.time.Instant;
import java.util.UUID;

public record SecurityAuditArchiveExportBatchResponse(
        UUID exportBatchId,
        int exportedCount,
        String filePath,
        String sinkType,
        Instant exportedAt
) {
    public static SecurityAuditArchiveExportBatchResponse from(SecurityAuditArchiveExportBatch batch) {
        return new SecurityAuditArchiveExportBatchResponse(
                batch.getExportBatchId(),
                batch.getExportedCount(),
                batch.getFilePath(),
                batch.getSinkType(),
                batch.getExportedAt()
        );
    }
}
