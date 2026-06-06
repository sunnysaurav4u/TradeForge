package com.sunny.trading.api.response;

import com.sunny.trading.domain.SecurityAuditEvent;
import com.sunny.trading.service.SecurityAuditService;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;

public record SecurityAuditEventResponse(
        UUID auditEventId,
        String actorUserId,
        String subjectUserId,
        String eventType,
        Map<String, Object> details,
        Instant createdAt,
        String ipAddress,
        String userAgent
) {
    public static SecurityAuditEventResponse from(SecurityAuditEvent event, SecurityAuditService securityAuditService) {
        return new SecurityAuditEventResponse(
                event.getAuditEventId(),
                event.getActorUserId(),
                event.getSubjectUserId(),
                event.getEventType(),
                securityAuditService.parseDetails(event.getDetails()),
                event.getCreatedAt(),
                event.getIpAddress(),
                event.getUserAgent()
        );
    }
}
