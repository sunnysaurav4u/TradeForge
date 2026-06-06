package com.sunny.trading.api.response;

import com.sunny.trading.domain.SecurityAuditEventArchive;
import com.sunny.trading.service.SecurityAuditService;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;

public record SecurityAuditEventArchiveResponse(
        UUID archiveEventId,
        UUID originalAuditEventId,
        String actorUserId,
        String subjectUserId,
        String eventType,
        Map<String, Object> details,
        Instant createdAt,
        Instant archivedAt,
        String ipAddress,
        String userAgent
) {
    public static SecurityAuditEventArchiveResponse from(SecurityAuditEventArchive event, SecurityAuditService securityAuditService) {
        return new SecurityAuditEventArchiveResponse(
                event.getArchiveEventId(),
                event.getOriginalAuditEventId(),
                event.getActorUserId(),
                event.getSubjectUserId(),
                event.getEventType(),
                securityAuditService.parseDetails(event.getDetails()),
                event.getCreatedAt(),
                event.getArchivedAt(),
                event.getIpAddress(),
                event.getUserAgent()
        );
    }
}
