package com.sunny.trading.api.response;

import java.time.Instant;
import java.util.UUID;

public record SecurityAuditArchiveExportResponse(
        UUID exportBatchId,
        int exportedCount,
        String filePath,
        Instant exportedAt
) {
}
