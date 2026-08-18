package com.sunny.trading.service;

import com.sunny.trading.domain.SecurityAuditArchiveExportBatch;
import com.sunny.trading.domain.SecurityAuditEventArchive;
import com.sunny.trading.repository.SecurityAuditArchiveExportBatchRepository;
import com.sunny.trading.repository.SecurityAuditEventArchiveRepository;
import jakarta.transaction.Transactional;
import org.springframework.data.domain.PageRequest;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Service
public class SecurityAuditArchiveExportService {
    private final SecurityAuditEventArchiveRepository securityAuditEventArchiveRepository;
    private final SecurityAuditArchiveExportBatchRepository securityAuditArchiveExportBatchRepository;
    private final SecurityAuditArchiveSinkSelector securityAuditArchiveSinkSelector;
    private final boolean enabled;

    public SecurityAuditArchiveExportService(
            SecurityAuditEventArchiveRepository securityAuditEventArchiveRepository,
            SecurityAuditArchiveExportBatchRepository securityAuditArchiveExportBatchRepository,
            SecurityAuditArchiveSinkSelector securityAuditArchiveSinkSelector,
            @Value("${trading.security.audit.archive.export.enabled:true}") boolean enabled
    ) {
        this.securityAuditEventArchiveRepository = securityAuditEventArchiveRepository;
        this.securityAuditArchiveExportBatchRepository = securityAuditArchiveExportBatchRepository;
        this.securityAuditArchiveSinkSelector = securityAuditArchiveSinkSelector;
        this.enabled = enabled;
    }

    public SecurityAuditArchiveExportResult exportPendingArchives() {
        if (!enabled) {
            throw new IllegalStateException("Security audit archive export is disabled");
        }

        List<SecurityAuditEventArchive> pendingArchives = securityAuditEventArchiveRepository.findTop1000ByExportedAtIsNullOrderByArchivedAtAsc();
        if (pendingArchives.isEmpty()) {
            return new SecurityAuditArchiveExportResult(null, 0, null, Instant.now());
        }

        UUID exportBatchId = UUID.randomUUID();
        Instant exportedAt = Instant.now();
        SecurityAuditArchiveSink securityAuditArchiveSink = securityAuditArchiveSinkSelector.current();
        SecurityAuditArchiveSink.ExportResult exportResult = securityAuditArchiveSink.export(pendingArchives, exportBatchId, exportedAt);
        securityAuditArchiveExportBatchRepository.save(new SecurityAuditArchiveExportBatch(
                exportBatchId,
                pendingArchives.size(),
                exportResult.location(),
                securityAuditArchiveSink.sinkType(),
                exportedAt
        ));
        markExported(pendingArchives, exportBatchId, exportedAt);
        return new SecurityAuditArchiveExportResult(exportBatchId, pendingArchives.size(), exportResult.location(), exportedAt);
    }

    public List<SecurityAuditArchiveExportBatch> listExportBatches(String sinkType, int page, int size) {
        int normalizedPage = Math.max(page, 0);
        int normalizedSize = Math.max(1, Math.min(size, 200));
        PageRequest pageRequest = PageRequest.of(normalizedPage, normalizedSize);

        return (sinkType == null || sinkType.isBlank())
                ? securityAuditArchiveExportBatchRepository.findAllByOrderByExportedAtDesc(pageRequest).getContent()
                : securityAuditArchiveExportBatchRepository.findAllBySinkTypeOrderByExportedAtDesc(sinkType, pageRequest).getContent();
    }

    @Transactional
    protected void markExported(List<SecurityAuditEventArchive> pendingArchives, UUID exportBatchId, Instant exportedAt) {
        for (SecurityAuditEventArchive pendingArchive : pendingArchives) {
            pendingArchive.markExported(exportBatchId, exportedAt);
        }
        securityAuditEventArchiveRepository.saveAll(pendingArchives);
    }

    public record SecurityAuditArchiveExportResult(
            UUID exportBatchId,
            int exportedCount,
            String filePath,
            Instant exportedAt
    ) {
    }
}
