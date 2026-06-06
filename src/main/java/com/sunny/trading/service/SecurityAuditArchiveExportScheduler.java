package com.sunny.trading.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

@Service
public class SecurityAuditArchiveExportScheduler {
    private static final Logger LOGGER = LoggerFactory.getLogger(SecurityAuditArchiveExportScheduler.class);

    private final SecurityAuditArchiveExportService securityAuditArchiveExportService;
    private final boolean enabled;

    public SecurityAuditArchiveExportScheduler(
            SecurityAuditArchiveExportService securityAuditArchiveExportService,
            @Value("${trading.security.audit.archive.export.scheduler.enabled:true}") boolean enabled
    ) {
        this.securityAuditArchiveExportService = securityAuditArchiveExportService;
        this.enabled = enabled;
    }

    @Scheduled(fixedDelayString = "${trading.security.audit.archive.export.fixed-delay-ms:3600000}")
    public void exportPendingArchives() {
        if (!enabled) {
            return;
        }
        SecurityAuditArchiveExportService.SecurityAuditArchiveExportResult result = securityAuditArchiveExportService.exportPendingArchives();
        if (result.exportedCount() > 0) {
            LOGGER.info("exportedSecurityAuditArchive count={} batchId={} filePath={}",
                    result.exportedCount(),
                    result.exportBatchId(),
                    result.filePath());
        }
    }
}
