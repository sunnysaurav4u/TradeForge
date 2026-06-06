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
@Table(name = "security_audit_events")
public class SecurityAuditEvent {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID auditEventId;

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

    protected SecurityAuditEvent() {
    }

    public SecurityAuditEvent(
            String actorUserId,
            String subjectUserId,
            String eventType,
            String details,
            String ipAddress,
            String userAgent
    ) {
        this.actorUserId = actorUserId;
        this.subjectUserId = subjectUserId;
        this.eventType = eventType;
        this.details = details;
        this.createdAt = Instant.now();
        this.ipAddress = ipAddress;
        this.userAgent = userAgent;
    }

    public UUID getAuditEventId() {
        return auditEventId;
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
}
