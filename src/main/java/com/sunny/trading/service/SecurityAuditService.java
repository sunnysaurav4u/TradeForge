package com.sunny.trading.service;

import com.sunny.trading.domain.SecurityAuditEvent;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.sunny.trading.repository.SecurityAuditEventRepository;
import jakarta.transaction.Transactional;
import org.springframework.lang.Nullable;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;

@Service
public class SecurityAuditService {
    private static final TypeReference<Map<String, Object>> MAP_TYPE = new TypeReference<>() {
    };

    private final SecurityAuditEventRepository securityAuditEventRepository;
    private final RequestMetadataService requestMetadataService;
    private final ObjectMapper objectMapper;

    public SecurityAuditService(
            SecurityAuditEventRepository securityAuditEventRepository,
            RequestMetadataService requestMetadataService,
            ObjectMapper objectMapper
    ) {
        this.securityAuditEventRepository = securityAuditEventRepository;
        this.requestMetadataService = requestMetadataService;
        this.objectMapper = objectMapper;
    }

    @Transactional
    public void record(@Nullable String actorUserId, @Nullable String subjectUserId, String eventType, Map<String, Object> details) {
        RequestMetadataService.RequestMetadata requestMetadata = requestMetadataService.current();
        securityAuditEventRepository.save(new SecurityAuditEvent(
                actorUserId,
                subjectUserId,
                eventType,
                writeJson(details),
                requestMetadata.ipAddress(),
                requestMetadata.userAgent()
        ));
    }

    @Transactional
    public void recordForCurrentActor(@Nullable String subjectUserId, String eventType, Map<String, Object> details) {
        record(currentActorUserId(), subjectUserId, eventType, details);
    }

    public Map<String, Object> parseDetails(String details) {
        try {
            return objectMapper.readValue(details, MAP_TYPE);
        } catch (JsonProcessingException exception) {
            return Map.of("message", details);
        }
    }

    public List<SecurityAuditEvent> list(@Nullable String userId) {
        if (userId == null || userId.isBlank()) {
            return securityAuditEventRepository.findAll().stream()
                    .sorted((left, right) -> right.getCreatedAt().compareTo(left.getCreatedAt()))
                    .toList();
        }
        return securityAuditEventRepository.findAllBySubjectUserIdOrderByCreatedAtDesc(userId);
    }

    @Nullable
    public String currentActorUserId() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || authentication.getName() == null || "anonymousUser".equals(authentication.getName())) {
            return null;
        }
        return authentication.getName();
    }

    private String writeJson(Map<String, Object> details) {
        try {
            return objectMapper.writeValueAsString(details);
        } catch (JsonProcessingException exception) {
            throw new IllegalStateException("Unable to serialize security audit details", exception);
        }
    }
}
