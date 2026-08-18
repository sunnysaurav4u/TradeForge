package com.sunny.trading.service;

import com.sunny.trading.domain.SecurityAuditEvent;
import com.sunny.trading.domain.SecurityAuditEventArchive;
import com.sunny.trading.repository.SecurityAuditEventArchiveRepository;
import com.sunny.trading.repository.SecurityAuditEventRepository;
import jakarta.transaction.Transactional;
import org.springframework.lang.Nullable;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.List;

@Service
public class SecurityAuditArchiveService {
    private final SecurityAuditEventRepository securityAuditEventRepository;
    private final SecurityAuditEventArchiveRepository securityAuditEventArchiveRepository;

    public SecurityAuditArchiveService(
            SecurityAuditEventRepository securityAuditEventRepository,
            SecurityAuditEventArchiveRepository securityAuditEventArchiveRepository
    ) {
        this.securityAuditEventRepository = securityAuditEventRepository;
        this.securityAuditEventArchiveRepository = securityAuditEventArchiveRepository;
    }

    @Transactional
    public long archiveExpiredEvents(Instant cutoff) {
        List<SecurityAuditEvent> expiredEvents = securityAuditEventRepository.findAllByCreatedAtBefore(cutoff);
        if (expiredEvents.isEmpty()) {
            return 0;
        }

        Instant archivedAt = Instant.now();
        securityAuditEventArchiveRepository.saveAll(
                expiredEvents.stream()
                        .map(event -> SecurityAuditEventArchive.from(event, archivedAt))
                        .toList()
        );
        securityAuditEventRepository.deleteAllInBatch(expiredEvents);
        return expiredEvents.size();
    }

    public List<SecurityAuditEventArchive> list(@Nullable String userId) {
        if (userId == null || userId.isBlank()) {
            return securityAuditEventArchiveRepository.findAll().stream()
                    .sorted((left, right) -> right.getArchivedAt().compareTo(left.getArchivedAt()))
                    .toList();
        }
        return securityAuditEventArchiveRepository.findAllBySubjectUserIdOrderByArchivedAtDesc(userId);
    }
}
