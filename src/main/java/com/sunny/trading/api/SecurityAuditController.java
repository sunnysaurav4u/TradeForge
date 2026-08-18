package com.sunny.trading.api;

import com.sunny.trading.api.response.SecurityAuditEventResponse;
import com.sunny.trading.api.response.SecurityAuditEventArchiveResponse;
import com.sunny.trading.api.response.SecurityAuditArchiveExportBatchResponse;
import com.sunny.trading.api.response.SecurityAuditArchiveExportResponse;
import com.sunny.trading.service.SecurityAuditArchiveService;
import com.sunny.trading.service.SecurityAuditArchiveExportService;
import com.sunny.trading.service.SecurityAuditService;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/security-audit-events")
public class SecurityAuditController {
    private final SecurityAuditService securityAuditService;
    private final SecurityAuditArchiveService securityAuditArchiveService;
    private final SecurityAuditArchiveExportService securityAuditArchiveExportService;

    public SecurityAuditController(
            SecurityAuditService securityAuditService,
            SecurityAuditArchiveService securityAuditArchiveService,
            SecurityAuditArchiveExportService securityAuditArchiveExportService
    ) {
        this.securityAuditService = securityAuditService;
        this.securityAuditArchiveService = securityAuditArchiveService;
        this.securityAuditArchiveExportService = securityAuditArchiveExportService;
    }

    @GetMapping
    @PreAuthorize("hasRole('ADMIN')")
    public List<SecurityAuditEventResponse> list(@RequestParam(required = false) String userId) {
        return securityAuditService.list(userId).stream()
                .map(event -> SecurityAuditEventResponse.from(event, securityAuditService))
                .toList();
    }

    @GetMapping("/archive")
    @PreAuthorize("hasRole('ADMIN')")
    public List<SecurityAuditEventArchiveResponse> listArchived(@RequestParam(required = false) String userId) {
        return securityAuditArchiveService.list(userId).stream()
                .map(event -> SecurityAuditEventArchiveResponse.from(event, securityAuditService))
                .toList();
    }

    @PostMapping("/archive/exports")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('ADMIN')")
    public SecurityAuditArchiveExportResponse exportArchived() {
        SecurityAuditArchiveExportService.SecurityAuditArchiveExportResult result = securityAuditArchiveExportService.exportPendingArchives();
        return new SecurityAuditArchiveExportResponse(
                result.exportBatchId(),
                result.exportedCount(),
                result.filePath(),
                result.exportedAt()
        );
    }

    @GetMapping("/archive/exports")
    @PreAuthorize("hasRole('ADMIN')")
    public List<SecurityAuditArchiveExportBatchResponse> listExportBatches(
            @RequestParam(required = false) String sinkType,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(required = false) Integer size,
            @RequestParam(required = false) Integer limit
    ) {
        int requestedSize = size != null ? size : (limit != null ? limit : 50);
        return securityAuditArchiveExportService.listExportBatches(sinkType, page, requestedSize).stream()
                .map(SecurityAuditArchiveExportBatchResponse::from)
                .toList();
    }
}
