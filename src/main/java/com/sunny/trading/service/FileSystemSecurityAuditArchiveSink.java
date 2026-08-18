package com.sunny.trading.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.sunny.trading.domain.SecurityAuditEventArchive;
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
public class FileSystemSecurityAuditArchiveSink implements SecurityAuditArchiveSink {
    private static final DateTimeFormatter EXPORT_TIMESTAMP_FORMAT =
            DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss").withZone(ZoneOffset.UTC);
    private static final String SINK_TYPE = "FILESYSTEM_JSONL";

    private final ObjectMapper objectMapper;
    private final Path exportDirectory;

    public FileSystemSecurityAuditArchiveSink(
            ObjectMapper objectMapper,
            @Value("${trading.security.audit.archive.export.directory:exports/security-audit}") String exportDirectory
    ) {
        this.objectMapper = objectMapper;
        this.exportDirectory = Path.of(exportDirectory);
    }

    @Override
    public ExportResult export(List<SecurityAuditEventArchive> archives, UUID exportBatchId, Instant exportedAt) {
        Path outputFile = exportDirectory.resolve("security-audit-archive-" + EXPORT_TIMESTAMP_FORMAT.format(exportedAt) + "-" + exportBatchId + ".jsonl");
        try {
            Files.createDirectories(outputFile.getParent());
            StringBuilder builder = new StringBuilder();
            for (SecurityAuditEventArchive archive : archives) {
                Map<String, Object> exportRecord = new LinkedHashMap<>();
                exportRecord.put("archiveEventId", archive.getArchiveEventId());
                exportRecord.put("originalAuditEventId", archive.getOriginalAuditEventId());
                exportRecord.put("actorUserId", archive.getActorUserId());
                exportRecord.put("subjectUserId", archive.getSubjectUserId());
                exportRecord.put("eventType", archive.getEventType());
                exportRecord.put("details", readDetails(archive.getDetails()));
                exportRecord.put("createdAt", archive.getCreatedAt());
                exportRecord.put("archivedAt", archive.getArchivedAt());
                exportRecord.put("ipAddress", archive.getIpAddress());
                exportRecord.put("userAgent", archive.getUserAgent());
                exportRecord.put("exportBatchId", exportBatchId);
                exportRecord.put("exportedAt", exportedAt);
                builder.append(objectMapper.writeValueAsString(exportRecord)).append('\n');
            }
            Files.writeString(outputFile, builder.toString(), StandardCharsets.UTF_8);
            return new ExportResult(outputFile.toAbsolutePath().toString());
        } catch (IOException exception) {
            throw new IllegalStateException("Unable to export security audit archive", exception);
        }
    }

    @Override
    public String sinkType() {
        return SINK_TYPE;
    }

    private Object readDetails(String details) throws JsonProcessingException {
        return objectMapper.readValue(details, Object.class);
    }
}
