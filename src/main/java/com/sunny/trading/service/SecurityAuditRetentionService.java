package com.sunny.trading.service;
import jakarta.transaction.Transactional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.Instant;

@Service
public class SecurityAuditRetentionService {
    private static final Logger LOGGER = LoggerFactory.getLogger(SecurityAuditRetentionService.class);

    private final SecurityAuditArchiveService securityAuditArchiveService;
    private final boolean enabled;
    private final Duration retentionPeriod;

    public SecurityAuditRetentionService(
            SecurityAuditArchiveService securityAuditArchiveService,
            @Value("${trading.security.audit.retention.enabled:true}") boolean enabled,
            @Value("${trading.security.audit.retention.days:90}") long retentionDays
    ) {
        this.securityAuditArchiveService = securityAuditArchiveService;
        this.enabled = enabled;
        this.retentionPeriod = Duration.ofDays(retentionDays);
    }

    @Scheduled(fixedDelayString = "${trading.security.audit.retention.fixed-delay-ms:86400000}")
    @Transactional
    public void purgeExpiredEvents() {
        if (!enabled) {
            return;
        }
        Instant cutoff = Instant.now().minus(retentionPeriod);
        long archivedCount = securityAuditArchiveService.archiveExpiredEvents(cutoff);
        if (archivedCount > 0) {
            LOGGER.info("archivedSecurityAuditEvents count={} cutoff={}", archivedCount, cutoff);
        }
    }
}
