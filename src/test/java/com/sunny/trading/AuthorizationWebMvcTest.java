package com.sunny.trading;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.sunny.trading.api.AuthController;
import com.sunny.trading.api.GlobalExceptionHandler;
import com.sunny.trading.api.NotificationController;
import com.sunny.trading.api.OrderController;
import com.sunny.trading.api.SecurityAuditController;
import com.sunny.trading.api.UserAccountController;
import com.sunny.trading.api.WalletController;
import com.sunny.trading.api.request.CreateUserRequest;
import com.sunny.trading.api.request.DepositFundsRequest;
import com.sunny.trading.api.request.RefreshTokenRequest;
import com.sunny.trading.api.request.UpdateSessionLabelRequest;
import com.sunny.trading.api.request.UpdateUserStatusRequest;
import com.sunny.trading.api.response.RefreshTokenSessionResponse;
import com.sunny.trading.config.SecurityConfig;
import com.sunny.trading.domain.SecurityAuditEvent;
import com.sunny.trading.domain.SecurityAuditEventArchive;
import com.sunny.trading.domain.UserAccount;
import com.sunny.trading.domain.UserRole;
import com.sunny.trading.domain.Wallet;
import com.sunny.trading.repository.UserAccountRepository;
import com.sunny.trading.service.AuthService;
import com.sunny.trading.service.NotificationService;
import com.sunny.trading.service.OrderService;
import com.sunny.trading.service.RefreshTokenService;
import com.sunny.trading.service.SecurityAuditArchiveService;
import com.sunny.trading.service.SecurityAuditArchiveExportService;
import com.sunny.trading.service.SecurityAuditService;
import com.sunny.trading.service.UserAccountService;
import com.sunny.trading.service.WalletService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest({
        UserAccountController.class,
        WalletController.class,
        OrderController.class,
        NotificationController.class,
        AuthController.class,
        SecurityAuditController.class
})
@Import({SecurityConfig.class, GlobalExceptionHandler.class})
class AuthorizationWebMvcTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockBean
    private UserAccountService userAccountService;

    @MockBean
    private AuthService authService;

    @MockBean
    private WalletService walletService;

    @MockBean
    private OrderService orderService;

    @MockBean
    private NotificationService notificationService;

    @MockBean
    private RefreshTokenService refreshTokenService;

    @MockBean
    private SecurityAuditService securityAuditService;

    @MockBean
    private SecurityAuditArchiveService securityAuditArchiveService;

    @MockBean
    private SecurityAuditArchiveExportService securityAuditArchiveExportService;

    @MockBean
    private UserAccountRepository userAccountRepository;

    @MockBean
    private JwtDecoder jwtDecoder;

    @MockBean
    private JwtEncoder jwtEncoder;

    @Test
    void unauthenticatedUserCannotAccessProtectedEndpoint() throws Exception {
        mockMvc.perform(get("/api/users"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void unauthenticatedUserCanLogoutWithRefreshToken() throws Exception {
        mockMvc.perform(post("/api/auth/logout")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsBytes(new RefreshTokenRequest("refresh-token-value"))))
                .andExpect(status().isNoContent());
    }

    @Test
    @WithMockUser(username = "trader1", roles = "TRADER")
    void traderCanListAndRevokeOwnSessions() throws Exception {
        UUID refreshTokenId = UUID.randomUUID();
        when(authService.listSessions(anyString(), any())).thenReturn(List.of(
                new RefreshTokenSessionResponse(
                        refreshTokenId,
                        Instant.parse("2026-05-06T10:15:30Z"),
                        Instant.parse("2026-05-20T10:15:30Z"),
                        null,
                        true,
                        true,
                        "203.0.113.10",
                        "Mozilla/5.0",
                        "My MacBook"
                )
        ));

        mockMvc.perform(get("/api/auth/sessions"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].refreshTokenId").value(refreshTokenId.toString()))
                .andExpect(jsonPath("$[0].active").value(true))
                .andExpect(jsonPath("$[0].currentSession").value(true))
                .andExpect(jsonPath("$[0].createdIpAddress").value("203.0.113.10"))
                .andExpect(jsonPath("$[0].createdUserAgent").value("Mozilla/5.0"))
                .andExpect(jsonPath("$[0].deviceLabel").value("My MacBook"));

        mockMvc.perform(delete("/api/auth/sessions/" + refreshTokenId))
                .andExpect(status().isNoContent());

        mockMvc.perform(put("/api/auth/sessions/" + refreshTokenId + "/label")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsBytes(new UpdateSessionLabelRequest("Work Laptop"))))
                .andExpect(status().isNoContent());

        mockMvc.perform(put("/api/auth/sessions/current/label")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsBytes(new UpdateSessionLabelRequest("Current Laptop"))))
                .andExpect(status().isNoContent());

        mockMvc.perform(post("/api/auth/sessions/revoke-others"))
                .andExpect(status().isNoContent());
    }

    @Test
    @WithMockUser(username = "trader1", roles = "TRADER")
    void traderCannotCreateUsers() throws Exception {
        CreateUserRequest request = new CreateUserRequest(
                "trader3",
                "trader3@example.com",
                "Trader Three",
                "secret123",
                UserRole.TRADER
        );

        mockMvc.perform(post("/api/users")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsBytes(request)))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(username = "trader1", roles = "TRADER")
    void traderCanReadOwnProfileButNotAnotherUsersWallet() throws Exception {
        when(userAccountService.get("trader1")).thenReturn(
                new UserAccount("trader1", "trader1@example.com", "Trader One", "$2a$10$encoded", UserRole.TRADER)
        );

        mockMvc.perform(get("/api/users/trader1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.userId").value("trader1"))
                .andExpect(jsonPath("$.email").value("trader1@example.com"))
                .andExpect(jsonPath("$.passwordHash").doesNotExist());

        mockMvc.perform(get("/api/wallets/users/trader2"))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(username = "admin1", roles = "ADMIN")
    void adminCanDepositFundsForTrader() throws Exception {
        when(walletService.deposit(any(DepositFundsRequest.class))).thenReturn(
                new Wallet("trader1", new BigDecimal("500.0000"))
        );

        mockMvc.perform(post("/api/wallets/deposits")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsBytes(new DepositFundsRequest("trader1", new BigDecimal("500.0000")))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.userId").value("trader1"))
                .andExpect(jsonPath("$.availableCash").value(500.0000))
                .andExpect(jsonPath("$.heldCash").value(0.0000));
    }

    @Test
    @WithMockUser(username = "trader1", roles = "TRADER")
    void traderCannotUseAdminOnlyEndpoints() throws Exception {
        mockMvc.perform(post("/api/orders/" + UUID.randomUUID() + "/executions")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"quantity":1,"executionPrice":100.00}
                                """))
                .andExpect(status().isForbidden());

        mockMvc.perform(delete("/api/notifications/" + UUID.randomUUID()))
                .andExpect(status().isForbidden());

        mockMvc.perform(put("/api/users/trader1/status")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsBytes(new UpdateUserStatusRequest(true, false))))
                .andExpect(status().isForbidden());

        mockMvc.perform(delete("/api/users/trader1/refresh-tokens"))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/security-audit-events"))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/security-audit-events/archive"))
                .andExpect(status().isForbidden());

        mockMvc.perform(post("/api/security-audit-events/archive/exports"))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(username = "admin1", roles = "ADMIN")
    void adminCanUpdateUserStatus() throws Exception {
        UserAccount updatedUser = new UserAccount("trader1", "trader1@example.com", "Trader One", "$2a$10$encoded", UserRole.TRADER);
        updatedUser.setEnabled(false);
        when(userAccountService.updateStatus(any(), any(UpdateUserStatusRequest.class))).thenReturn(updatedUser);

        mockMvc.perform(put("/api/users/trader1/status")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsBytes(new UpdateUserStatusRequest(false, false))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.userId").value("trader1"))
                .andExpect(jsonPath("$.enabled").value(false))
                .andExpect(jsonPath("$.locked").value(false))
                .andExpect(jsonPath("$.failedLoginAttempts").value(0));
    }

    @Test
    @WithMockUser(username = "admin1", roles = "ADMIN")
    void adminCanRevokeRefreshTokensAndReadSecurityAuditEvents() throws Exception {
        when(securityAuditService.list("trader1")).thenReturn(List.of(
                new SecurityAuditEvent(
                        "admin1",
                        "trader1",
                        "USER_STATUS_UPDATED",
                        "{\"enabled\":true,\"locked\":false}",
                        "198.51.100.25",
                        "Mozilla/5.0"
                )
        ));
        when(securityAuditService.parseDetails("{\"enabled\":true,\"locked\":false}"))
                .thenReturn(Map.of("enabled", true, "locked", false));

        mockMvc.perform(delete("/api/users/trader1/refresh-tokens"))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/api/security-audit-events")
                        .param("userId", "trader1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].actorUserId").value("admin1"))
                .andExpect(jsonPath("$[0].subjectUserId").value("trader1"))
                .andExpect(jsonPath("$[0].eventType").value("USER_STATUS_UPDATED"))
                .andExpect(jsonPath("$[0].details.enabled").value(true))
                .andExpect(jsonPath("$[0].details.locked").value(false))
                .andExpect(jsonPath("$[0].ipAddress").value("198.51.100.25"))
                .andExpect(jsonPath("$[0].userAgent").value("Mozilla/5.0"));
    }

    @Test
    @WithMockUser(username = "admin1", roles = "ADMIN")
    void adminCanReadArchivedSecurityAuditEvents() throws Exception {
        when(securityAuditArchiveService.list("trader1")).thenReturn(List.of(
                new SecurityAuditEventArchive(
                        UUID.randomUUID(),
                        "admin1",
                        "trader1",
                        "USER_STATUS_UPDATED",
                        "{\"enabled\":true,\"locked\":false}",
                        Instant.parse("2026-05-01T10:15:30Z"),
                        "198.51.100.25",
                        "Mozilla/5.0",
                        Instant.parse("2026-06-01T10:15:30Z")
                )
        ));
        when(securityAuditService.parseDetails("{\"enabled\":true,\"locked\":false}"))
                .thenReturn(Map.of("enabled", true, "locked", false));

        mockMvc.perform(get("/api/security-audit-events/archive")
                        .param("userId", "trader1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].actorUserId").value("admin1"))
                .andExpect(jsonPath("$[0].subjectUserId").value("trader1"))
                .andExpect(jsonPath("$[0].eventType").value("USER_STATUS_UPDATED"))
                .andExpect(jsonPath("$[0].details.enabled").value(true))
                .andExpect(jsonPath("$[0].archivedAt").value("2026-06-01T10:15:30Z"));
    }

    @Test
    @WithMockUser(username = "admin1", roles = "ADMIN")
    void adminCanExportArchivedSecurityAuditEvents() throws Exception {
        when(securityAuditArchiveExportService.exportPendingArchives()).thenReturn(
                new SecurityAuditArchiveExportService.SecurityAuditArchiveExportResult(
                        UUID.randomUUID(),
                        5,
                        "/tmp/security-audit-archive-export.jsonl",
                        Instant.parse("2026-06-06T12:15:30Z")
                )
        );

        mockMvc.perform(post("/api/security-audit-events/archive/exports"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.exportedCount").value(5))
                .andExpect(jsonPath("$.filePath").value("/tmp/security-audit-archive-export.jsonl"))
                .andExpect(jsonPath("$.exportedAt").value("2026-06-06T12:15:30Z"));
    }

    @Test
    @WithMockUser(username = "admin1", roles = "ADMIN")
    void adminCanReadArchiveExportHistory() throws Exception {
        when(securityAuditArchiveExportService.listExportBatches(null, 0, 50)).thenReturn(List.of(
                new com.sunny.trading.domain.SecurityAuditArchiveExportBatch(
                        UUID.fromString("aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa"),
                        5,
                        "/tmp/security-audit-archive-export.jsonl",
                        "FILESYSTEM_JSONL",
                        Instant.parse("2026-06-06T12:15:30Z")
                )
        ));

        mockMvc.perform(get("/api/security-audit-events/archive/exports"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].exportBatchId").value("aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa"))
                .andExpect(jsonPath("$[0].exportedCount").value(5))
                .andExpect(jsonPath("$[0].sinkType").value("FILESYSTEM_JSONL"))
                .andExpect(jsonPath("$[0].filePath").value("/tmp/security-audit-archive-export.jsonl"));
    }

    @Test
    @WithMockUser(username = "admin1", roles = "ADMIN")
    void adminCanFilterArchiveExportHistory() throws Exception {
        when(securityAuditArchiveExportService.listExportBatches("OBJECT_STORAGE_COMPAT_JSONL", 1, 10)).thenReturn(List.of(
                new com.sunny.trading.domain.SecurityAuditArchiveExportBatch(
                        UUID.fromString("bbbbbbbb-bbbb-bbbb-bbbb-bbbbbbbbbbbb"),
                        3,
                        "object-storage://security-audit-archive/archive-events/2026/06/30/export.jsonl",
                        "OBJECT_STORAGE_COMPAT_JSONL",
                        Instant.parse("2026-06-30T12:15:30Z")
                )
        ));

        mockMvc.perform(get("/api/security-audit-events/archive/exports")
                        .param("sinkType", "OBJECT_STORAGE_COMPAT_JSONL")
                        .param("page", "1")
                        .param("size", "10"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].exportBatchId").value("bbbbbbbb-bbbb-bbbb-bbbb-bbbbbbbbbbbb"))
                .andExpect(jsonPath("$[0].sinkType").value("OBJECT_STORAGE_COMPAT_JSONL"));
    }
}
