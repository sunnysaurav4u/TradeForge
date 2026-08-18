package com.sunny.trading.service;

import com.sunny.trading.api.request.LoginRequest;
import com.sunny.trading.api.request.RefreshTokenRequest;
import com.sunny.trading.api.request.UpdateSessionLabelRequest;
import com.sunny.trading.api.response.LoginResponse;
import com.sunny.trading.api.response.RefreshTokenSessionResponse;
import com.sunny.trading.domain.RefreshToken;
import com.sunny.trading.domain.UserAccount;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.authentication.LockedException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
public class AuthService {
    private final UserAccountService userAccountService;
    private final PasswordEncoder passwordEncoder;
    private final JwtTokenService jwtTokenService;
    private final RefreshTokenService refreshTokenService;
    private final SecurityAuditService securityAuditService;
    private final int maxFailedLoginAttempts;

    public AuthService(
            UserAccountService userAccountService,
            PasswordEncoder passwordEncoder,
            JwtTokenService jwtTokenService,
            RefreshTokenService refreshTokenService,
            SecurityAuditService securityAuditService,
            @Value("${trading.security.max-failed-login-attempts}") int maxFailedLoginAttempts
    ) {
        this.userAccountService = userAccountService;
        this.passwordEncoder = passwordEncoder;
        this.jwtTokenService = jwtTokenService;
        this.refreshTokenService = refreshTokenService;
        this.securityAuditService = securityAuditService;
        this.maxFailedLoginAttempts = maxFailedLoginAttempts;
    }

    public LoginResponse login(LoginRequest request) {
        UserAccount userAccount = userAccountService.get(request.userId());
        validateAccountState(userAccount);
        if (!passwordEncoder.matches(request.password(), userAccount.getPasswordHash())) {
            UserAccount savedUserAccount = userAccountService.recordFailedLogin(userAccount.getUserId(), maxFailedLoginAttempts);
            securityAuditService.record(
                    request.userId(),
                    request.userId(),
                    "LOGIN_FAILED",
                    Map.of(
                            "failedLoginAttempts", savedUserAccount.getFailedLoginAttempts(),
                            "locked", savedUserAccount.isLocked()
                    )
            );
            throw new BadCredentialsException("Invalid credentials");
        }

        UserAccount savedUserAccount = userAccountService.recordSuccessfulLogin(userAccount.getUserId());
        securityAuditService.record(savedUserAccount.getUserId(), savedUserAccount.getUserId(), "LOGIN_SUCCEEDED", Map.of(
                "issuedAccessToken", true,
                "issuedRefreshToken", true
        ));
        return issueTokens(savedUserAccount);
    }

    public LoginResponse refresh(RefreshTokenRequest request) {
        RefreshToken activeRefreshToken = refreshTokenService.getActiveToken(request.refreshToken());
        UserAccount userAccount = userAccountService.get(activeRefreshToken.getUserId());
        validateAccountState(userAccount);
        refreshTokenService.revoke(request.refreshToken());
        LoginResponse loginResponse = issueTokens(userAccount);
        securityAuditService.record(userAccount.getUserId(), userAccount.getUserId(), "REFRESH_TOKEN_ROTATED", Map.of(
                "rotation", "completed"
        ));
        return loginResponse;
    }

    public void logout(RefreshTokenRequest request) {
        RefreshToken activeRefreshToken = refreshTokenService.getActiveToken(request.refreshToken());
        refreshTokenService.revoke(request.refreshToken());
        securityAuditService.record(activeRefreshToken.getUserId(), activeRefreshToken.getUserId(), "LOGOUT_SUCCEEDED", Map.of(
                "refreshTokenRevoked", true
        ));
    }

    public List<RefreshTokenSessionResponse> listSessions(String userId, Object authentication) {
        UUID currentSessionId = currentSessionId(authentication);
        return refreshTokenService.listSessionsForUser(userId).stream()
                .map(refreshToken -> RefreshTokenSessionResponse.from(refreshToken, refreshToken.getRefreshTokenId().equals(currentSessionId)))
                .toList();
    }

    public void revokeSession(String userId, UUID refreshTokenId) {
        refreshTokenService.revokeSessionForUser(userId, refreshTokenId);
    }

    public void updateSessionLabel(String userId, UUID refreshTokenId, UpdateSessionLabelRequest request) {
        refreshTokenService.updateSessionLabelForUser(userId, refreshTokenId, request.deviceLabel());
    }

    public void updateCurrentSessionLabel(String userId, Object authentication, UpdateSessionLabelRequest request) {
        refreshTokenService.updateSessionLabelForUser(userId, currentSessionId(authentication), request.deviceLabel());
    }

    public void revokeOtherSessions(String userId, Object authentication) {
        refreshTokenService.revokeOtherSessionsForUser(userId, currentSessionId(authentication));
    }

    private LoginResponse issueTokens(UserAccount userAccount) {
        RefreshTokenService.RefreshTokenIssueResult refreshToken = refreshTokenService.issue(userAccount);
        JwtTokenService.TokenIssueResult accessToken = jwtTokenService.issueAccessToken(userAccount, refreshToken.refreshTokenId());
        return new LoginResponse(
                "Bearer",
                accessToken.token(),
                accessToken.expiresAt(),
                refreshToken.token(),
                refreshToken.expiresAt(),
                userAccount.getUserId(),
                userAccount.getRole()
        );
    }

    private UUID currentSessionId(Object authentication) {
        if (authentication instanceof JwtAuthenticationToken jwtAuthenticationToken) {
            String sessionId = jwtAuthenticationToken.getToken().getClaimAsString("session_id");
            if (sessionId != null && !sessionId.isBlank()) {
                return UUID.fromString(sessionId);
            }
        }
        throw new IllegalArgumentException("Current session context is unavailable");
    }

    private void validateAccountState(UserAccount userAccount) {
        if (!userAccount.isEnabled()) {
            securityAuditService.record(userAccount.getUserId(), userAccount.getUserId(), "AUTH_REJECTED_DISABLED", Map.of(
                    "reason", "ACCOUNT_DISABLED"
            ));
            throw new DisabledException("Account is disabled");
        }
        if (userAccount.isLocked()) {
            securityAuditService.record(userAccount.getUserId(), userAccount.getUserId(), "AUTH_REJECTED_LOCKED", Map.of(
                    "reason", "ACCOUNT_LOCKED"
            ));
            throw new LockedException("Account is locked");
        }
    }
}
