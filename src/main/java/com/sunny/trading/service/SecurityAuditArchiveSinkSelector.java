package com.sunny.trading.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

@Service
public class SecurityAuditArchiveSinkSelector {
    private final FileSystemSecurityAuditArchiveSink fileSystemSecurityAuditArchiveSink;
    private final ObjectStorageSecurityAuditArchiveSink objectStorageSecurityAuditArchiveSink;
    private final String sinkType;

    public SecurityAuditArchiveSinkSelector(
            FileSystemSecurityAuditArchiveSink fileSystemSecurityAuditArchiveSink,
            ObjectStorageSecurityAuditArchiveSink objectStorageSecurityAuditArchiveSink,
            @Value("${trading.security.audit.archive.export.sink-type:filesystem}") String sinkType
    ) {
        this.fileSystemSecurityAuditArchiveSink = fileSystemSecurityAuditArchiveSink;
        this.objectStorageSecurityAuditArchiveSink = objectStorageSecurityAuditArchiveSink;
        this.sinkType = sinkType;
    }

    public SecurityAuditArchiveSink current() {
        return switch (sinkType.toLowerCase()) {
            case "object-storage" -> objectStorageSecurityAuditArchiveSink;
            case "filesystem" -> fileSystemSecurityAuditArchiveSink;
            default -> throw new IllegalArgumentException("Unsupported security audit archive sink type: " + sinkType);
        };
    }
}
