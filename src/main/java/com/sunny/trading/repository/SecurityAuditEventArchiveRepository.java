package com.sunny.trading.repository;

import com.sunny.trading.domain.SecurityAuditEventArchive;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface SecurityAuditEventArchiveRepository extends JpaRepository<SecurityAuditEventArchive, UUID> {
    List<SecurityAuditEventArchive> findAllBySubjectUserIdOrderByArchivedAtDesc(String subjectUserId);
    List<SecurityAuditEventArchive> findTop1000ByExportedAtIsNullOrderByArchivedAtAsc();
}
