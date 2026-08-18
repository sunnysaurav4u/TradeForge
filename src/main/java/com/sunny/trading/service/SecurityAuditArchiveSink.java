package com.sunny.trading.service;

import com.sunny.trading.domain.SecurityAuditEventArchive;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public interface SecurityAuditArchiveSink {
    ExportResult export(List<SecurityAuditEventArchive> archives, UUID exportBatchId, Instant exportedAt);

    String sinkType();

    record ExportResult(String location) {
    }
}
