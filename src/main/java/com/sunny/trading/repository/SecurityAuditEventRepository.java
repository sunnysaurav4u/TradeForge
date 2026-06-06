package com.sunny.trading.repository;

import com.sunny.trading.domain.SecurityAuditEvent;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public interface SecurityAuditEventRepository extends JpaRepository<SecurityAuditEvent, UUID> {
    List<SecurityAuditEvent> findAllBySubjectUserIdOrderByCreatedAtDesc(String subjectUserId);
    List<SecurityAuditEvent> findAllByCreatedAtBefore(Instant cutoff);
    long deleteByCreatedAtBefore(Instant cutoff);
}
