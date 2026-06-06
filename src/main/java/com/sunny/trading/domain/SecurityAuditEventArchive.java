package com.sunny.trading.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "security_audit_event_archive")
public class SecurityAuditEventArchive {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID archiveEventId;

    @Column(nullable = false)
    private UUID originalAuditEventId;

    @Column
    private String actorUserId;

    @Column
    private String subjectUserId;

    @Column(nullable = false)
    private String eventType;

    @Column(nullable = false, length = 2000)
    private String details;

    @Column(nullable = false)
    private Instant createdAt;

    @Column
    private String ipAddress;

    @Column(length = 1000)
    private String userAgent;

    @Column(nullable = false)
    private Instant archivedAt;

    @Column
    private Instant exportedAt;

    @Column
    private UUID exportBatchId;

    protected SecurityAuditEventArchive() {
    }

    public SecurityAuditEventArchive(
            UUID originalAuditEventId,
            String actorUserId,
            String subjectUserId,
            String eventType,
            String details,
            Instant createdAt,
            String ipAddress,
            String userAgent,
            Instant archivedAt
    ) {
        this.originalAuditEventId = originalAuditEventId;
        this.actorUserId = actorUserId;
        this.subjectUserId = subjectUserId;
        this.eventType = eventType;
        this.details = details;
        this.createdAt = createdAt;
        this.ipAddress = ipAddress;
        this.userAgent = userAgent;
        this.archivedAt = archivedAt;
    }

    public static SecurityAuditEventArchive from(SecurityAuditEvent event, Instant archivedAt) {
        return new SecurityAuditEventArchive(
                event.getAuditEventId(),
                event.getActorUserId(),
                event.getSubjectUserId(),
                event.getEventType(),
                event.getDetails(),
                event.getCreatedAt(),
                event.getIpAddress(),
                event.getUserAgent(),
                archivedAt
        );
    }

    public void markExported(UUID exportBatchId, Instant exportedAt) {
        this.exportBatchId = exportBatchId;
        this.exportedAt = exportedAt;
    }

    public UUID getArchiveEventId() {
        return archiveEventId;
    }

    public UUID getOriginalAuditEventId() {
        return originalAuditEventId;
    }

    public String getActorUserId() {
        return actorUserId;
    }

    public String getSubjectUserId() {
        return subjectUserId;
    }

    public String getEventType() {
        return eventType;
    }

    public String getDetails() {
        return details;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public String getIpAddress() {
        return ipAddress;
    }

    public String getUserAgent() {
        return userAgent;
    }

    public Instant getArchivedAt() {
        return archivedAt;
    }

    public Instant getExportedAt() {
        return exportedAt;
    }

    public UUID getExportBatchId() {
        return exportBatchId;
    }
}
