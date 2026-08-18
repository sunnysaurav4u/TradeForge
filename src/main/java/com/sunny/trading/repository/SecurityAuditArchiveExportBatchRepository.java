package com.sunny.trading.repository;

import com.sunny.trading.domain.SecurityAuditArchiveExportBatch;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface SecurityAuditArchiveExportBatchRepository extends JpaRepository<SecurityAuditArchiveExportBatch, UUID> {
    Page<SecurityAuditArchiveExportBatch> findAllByOrderByExportedAtDesc(Pageable pageable);
    Page<SecurityAuditArchiveExportBatch> findAllBySinkTypeOrderByExportedAtDesc(String sinkType, Pageable pageable);
}
