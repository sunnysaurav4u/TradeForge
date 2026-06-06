package com.sunny.trading.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.sunny.trading.domain.SecurityAuditEventArchive;
import com.sunny.trading.repository.SecurityAuditEventArchiveRepository;
import jakarta.transaction.Transactional;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
public class SecurityAuditArchiveExportService {
    private static final DateTimeFormatter EXPORT_TIMESTAMP_FORMAT =
            DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss").withZone(ZoneOffset.UTC);

    private final SecurityAuditEventArchiveRepository securityAuditEventArchiveRepository;
    private final ObjectMapper objectMapper;
    private final Path exportDirectory;
    private final boolean enabled;

    public SecurityAuditArchiveExportService(
            SecurityAuditEventArchiveRepository securityAuditEventArchiveRepository,
            ObjectMapper objectMapper,
            @Value("${trading.security.audit.archive.export.directory:exports/security-audit}") String exportDirectory,
            @Value("${trading.security.audit.archive.export.enabled:true}") boolean enabled
    ) {
        this.securityAuditEventArchiveRepository = securityAuditEventArchiveRepository;
        this.objectMapper = objectMapper;
        this.exportDirectory = Path.of(exportDirectory);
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
        Path outputFile = exportDirectory.resolve("security-audit-archive-" + EXPORT_TIMESTAMP_FORMAT.format(exportedAt) + "-" + exportBatchId + ".jsonl");

        writeExportFile(outputFile, pendingArchives, exportBatchId, exportedAt);
        markExported(pendingArchives, exportBatchId, exportedAt);
        return new SecurityAuditArchiveExportResult(exportBatchId, pendingArchives.size(), outputFile.toAbsolutePath().toString(), exportedAt);
    }

    @Transactional
    protected void markExported(List<SecurityAuditEventArchive> pendingArchives, UUID exportBatchId, Instant exportedAt) {
        for (SecurityAuditEventArchive pendingArchive : pendingArchives) {
            pendingArchive.markExported(exportBatchId, exportedAt);
        }
        securityAuditEventArchiveRepository.saveAll(pendingArchives);
    }

    private void writeExportFile(Path outputFile, List<SecurityAuditEventArchive> pendingArchives, UUID exportBatchId, Instant exportedAt) {
        try {
            Files.createDirectories(outputFile.getParent());
            StringBuilder builder = new StringBuilder();
            for (SecurityAuditEventArchive pendingArchive : pendingArchives) {
                Map<String, Object> exportRecord = new LinkedHashMap<>();
                exportRecord.put("archiveEventId", pendingArchive.getArchiveEventId());
                exportRecord.put("originalAuditEventId", pendingArchive.getOriginalAuditEventId());
                exportRecord.put("actorUserId", pendingArchive.getActorUserId());
                exportRecord.put("subjectUserId", pendingArchive.getSubjectUserId());
                exportRecord.put("eventType", pendingArchive.getEventType());
                exportRecord.put("details", readDetails(pendingArchive.getDetails()));
                exportRecord.put("createdAt", pendingArchive.getCreatedAt());
                exportRecord.put("archivedAt", pendingArchive.getArchivedAt());
                exportRecord.put("ipAddress", pendingArchive.getIpAddress());
                exportRecord.put("userAgent", pendingArchive.getUserAgent());
                exportRecord.put("exportBatchId", exportBatchId);
                exportRecord.put("exportedAt", exportedAt);
                builder.append(objectMapper.writeValueAsString(exportRecord)).append('\n');
            }
            Files.writeString(outputFile, builder.toString(), StandardCharsets.UTF_8);
        } catch (IOException exception) {
            throw new IllegalStateException("Unable to export security audit archive", exception);
        }
    }

    private Object readDetails(String details) throws JsonProcessingException {
        return objectMapper.readValue(details, Object.class);
    }

    public record SecurityAuditArchiveExportResult(
            UUID exportBatchId,
            int exportedCount,
            String filePath,
            Instant exportedAt
    ) {
    }
}
