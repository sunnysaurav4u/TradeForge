package com.sunny.trading;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.sunny.trading.domain.SecurityAuditEvent;
import com.sunny.trading.domain.SecurityAuditEventArchive;
import com.sunny.trading.service.ObjectStorageSecurityAuditArchiveSink;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

class ObjectStorageSecurityAuditArchiveSinkTest {

    @Test
    void exportsAuditArchiveRecordsToS3CompatibleSink() {
        S3Client s3Client = mock(S3Client.class);
        ObjectStorageSecurityAuditArchiveSink sink = new ObjectStorageSecurityAuditArchiveSink(
                new ObjectMapper().registerModule(new JavaTimeModule()),
                s3Client,
                "security-audit-archive",
                "archive-events",
                "s3://security-audit-archive/"
        );

        UUID exportBatchId = UUID.fromString("aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa");
        Instant exportedAt = Instant.parse("2026-08-18T10:15:30Z");
        SecurityAuditEvent event = new SecurityAuditEvent(
                "admin1",
                "trader1",
                "USER_STATUS_UPDATED",
                "{\"enabled\":false}",
                "198.51.100.25",
                "Mozilla/5.0"
        );
        SecurityAuditEventArchive archive = SecurityAuditEventArchive.from(event, Instant.parse("2026-08-18T12:00:00Z"));

        var result = sink.export(List.of(archive), exportBatchId, exportedAt);

        ArgumentCaptor<PutObjectRequest> requestCaptor = ArgumentCaptor.forClass(PutObjectRequest.class);
        verify(s3Client).putObject(requestCaptor.capture(), any(RequestBody.class));

        PutObjectRequest request = requestCaptor.getValue();
        assertEquals("security-audit-archive", request.bucket());
        assertEquals(
                "archive-events/2026/08/18/security-audit-archive-aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa.jsonl",
                request.key()
        );
        assertEquals("application/x-ndjson", request.contentType());
        assertEquals(
                "s3://security-audit-archive/archive-events/2026/08/18/security-audit-archive-aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa.jsonl",
                result.location()
        );
        assertTrue(result.location().startsWith("s3://security-audit-archive/archive-events/2026/08/18/"));
    }
}
