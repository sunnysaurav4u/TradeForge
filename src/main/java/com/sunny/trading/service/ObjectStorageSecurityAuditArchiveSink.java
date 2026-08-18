package com.sunny.trading.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.sunny.trading.domain.SecurityAuditEventArchive;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import software.amazon.awssdk.auth.credentials.AwsBasicCredentials;
import software.amazon.awssdk.auth.credentials.AwsCredentialsProvider;
import software.amazon.awssdk.auth.credentials.DefaultCredentialsProvider;
import software.amazon.awssdk.auth.credentials.StaticCredentialsProvider;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.S3ClientBuilder;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;

import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
public class ObjectStorageSecurityAuditArchiveSink implements SecurityAuditArchiveSink {
    private static final DateTimeFormatter DATE_PATH_FORMAT =
            DateTimeFormatter.ofPattern("yyyy/MM/dd").withZone(ZoneOffset.UTC);
    private static final String SINK_TYPE = "OBJECT_STORAGE_S3_JSONL";

    private final ObjectMapper objectMapper;
    private final S3Client s3Client;
    private final String bucketName;
    private final String keyPrefix;
    private final String locationPrefix;

    public ObjectStorageSecurityAuditArchiveSink(
            ObjectMapper objectMapper,
            @Value("${trading.security.audit.archive.export.object-storage.region:ap-south-1}") String region,
            @Value("${trading.security.audit.archive.export.object-storage.bucket:security-audit-archive}") String bucketName,
            @Value("${trading.security.audit.archive.export.object-storage.key-prefix:archive-events}") String keyPrefix,
            @Value("${trading.security.audit.archive.export.object-storage.endpoint:}") String endpoint,
            @Value("${trading.security.audit.archive.export.object-storage.access-key:}") String accessKey,
            @Value("${trading.security.audit.archive.export.object-storage.secret-key:}") String secretKey,
            @Value("${trading.security.audit.archive.export.object-storage.path-style-access:true}") boolean pathStyleAccess
    ) {
        this(
                objectMapper,
                buildS3Client(region, endpoint, accessKey, secretKey, pathStyleAccess),
                bucketName,
                keyPrefix,
                "s3://" + bucketName + "/"
        );
    }

    public ObjectStorageSecurityAuditArchiveSink(
            ObjectMapper objectMapper,
            S3Client s3Client,
            String bucketName,
            String keyPrefix,
            String locationPrefix
    ) {
        this.objectMapper = objectMapper;
        this.s3Client = s3Client;
        this.bucketName = bucketName;
        this.keyPrefix = keyPrefix;
        this.locationPrefix = locationPrefix.endsWith("/") ? locationPrefix : locationPrefix + "/";
    }

    @Override
    public ExportResult export(List<SecurityAuditEventArchive> archives, UUID exportBatchId, Instant exportedAt) {
        String objectKey = keyPrefix + "/" + DATE_PATH_FORMAT.format(exportedAt) + "/security-audit-archive-" + exportBatchId + ".jsonl";
        try {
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
                exportRecord.put("bucket", bucketName);
                exportRecord.put("objectKey", objectKey);
                builder.append(objectMapper.writeValueAsString(exportRecord)).append('\n');
            }

            PutObjectRequest putObjectRequest = PutObjectRequest.builder()
                    .bucket(bucketName)
                    .key(objectKey)
                    .contentType("application/x-ndjson")
                    .build();
            s3Client.putObject(putObjectRequest, RequestBody.fromString(builder.toString(), StandardCharsets.UTF_8));
            return new ExportResult(locationPrefix + objectKey);
        } catch (Exception exception) {
            throw new IllegalStateException("Unable to export security audit archive to object storage sink", exception);
        }
    }

    @Override
    public String sinkType() {
        return SINK_TYPE;
    }

    private Object readDetails(String details) {
        try {
            return objectMapper.readValue(details, Object.class);
        } catch (JsonProcessingException exception) {
            throw new IllegalStateException("Unable to serialize security audit archive details", exception);
        }
    }

    private static S3Client buildS3Client(
            String region,
            String endpoint,
            String accessKey,
            String secretKey,
            boolean pathStyleAccess
    ) {
        S3ClientBuilder builder = S3Client.builder()
                .region(Region.of(region))
                .forcePathStyle(pathStyleAccess)
                .credentialsProvider(credentialsProvider(accessKey, secretKey));

        if (!endpoint.isBlank()) {
            builder.endpointOverride(URI.create(endpoint));
        }

        return builder.build();
    }

    private static AwsCredentialsProvider credentialsProvider(String accessKey, String secretKey) {
        if (!accessKey.isBlank() || !secretKey.isBlank()) {
            if (accessKey.isBlank() || secretKey.isBlank()) {
                throw new IllegalArgumentException("Both object storage access key and secret key must be provided together");
            }
            return StaticCredentialsProvider.create(AwsBasicCredentials.create(accessKey, secretKey));
        }
        return DefaultCredentialsProvider.create();
    }
}
