package com.sunny.trading;

import com.sunny.trading.api.request.CreateUserRequest;
import com.sunny.trading.api.request.LoginRequest;
import com.sunny.trading.api.request.RefreshTokenRequest;
import com.sunny.trading.api.response.LoginResponse;
import com.sunny.trading.domain.SecurityAuditEvent;
import com.sunny.trading.domain.UserRole;
import com.sunny.trading.repository.RefreshTokenRepository;
import com.sunny.trading.repository.SecurityAuditEventRepository;
import com.sunny.trading.repository.UserAccountRepository;
import com.sunny.trading.service.AuthService;
import com.sunny.trading.support.IntegrationTestSupport;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.authentication.LockedException;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;

class AuthenticationIntegrationTest extends IntegrationTestSupport {

    @Autowired
    private AuthService authService;

    @Autowired
    private com.sunny.trading.service.UserAccountService userAccountService;

    @Autowired
    private UserAccountRepository userAccountRepository;

    @Autowired
    private RefreshTokenRepository refreshTokenRepository;

    @Autowired
    private SecurityAuditEventRepository securityAuditEventRepository;

    @Test
    void loginIssuesAccessAndRefreshTokensAndRefreshRotatesToken() {
        userAccountService.create(new CreateUserRequest("trader1", "trader1@example.com", "Trader One", "secret123", UserRole.TRADER));

        LoginResponse loginResponse = authService.login(new LoginRequest("trader1", "secret123"));

        assertThat(loginResponse.accessToken()).isNotBlank();
        assertThat(loginResponse.refreshToken()).isNotBlank();
        assertThat(loginResponse.refreshTokenExpiresAt()).isAfter(loginResponse.accessTokenExpiresAt());
        assertThat(refreshTokenRepository.findAll()).hasSize(1);

        LoginResponse refreshResponse = authService.refresh(new RefreshTokenRequest(loginResponse.refreshToken()));

        assertThat(refreshResponse.accessToken()).isNotBlank();
        assertThat(refreshResponse.refreshToken()).isNotBlank();
        assertThat(refreshResponse.refreshToken()).isNotEqualTo(loginResponse.refreshToken());
        assertThat(refreshTokenRepository.findAll()).hasSize(2);
        assertThat(refreshTokenRepository.findAll())
                .filteredOn(token -> token.getRevokedAt() != null)
                .hasSize(1);
        assertThat(securityAuditEventRepository.findAll())
                .extracting(SecurityAuditEvent::getEventType)
                .contains("LOGIN_SUCCEEDED", "REFRESH_TOKEN_ROTATED");

        assertThrows(BadCredentialsException.class, () -> authService.refresh(new RefreshTokenRequest(loginResponse.refreshToken())));
    }

    @Test
    void repeatedFailedLoginsLockTheAccount() {
        userAccountService.create(new CreateUserRequest("trader1", "trader1@example.com", "Trader One", "secret123", UserRole.TRADER));

        for (int attempt = 1; attempt <= 5; attempt++) {
            assertThrows(BadCredentialsException.class, () -> authService.login(new LoginRequest("trader1", "wrong-password")));
        }

        var savedUser = userAccountRepository.findById("trader1").orElseThrow();
        assertThat(savedUser.getFailedLoginAttempts()).isEqualTo(5);
        assertThat(savedUser.isLocked()).isTrue();

        assertThrows(LockedException.class, () -> authService.login(new LoginRequest("trader1", "secret123")));
        assertThat(securityAuditEventRepository.findAll())
                .extracting(SecurityAuditEvent::getEventType)
                .contains("LOGIN_FAILED", "AUTH_REJECTED_LOCKED");
    }

    @Test
    void disabledAccountCannotLoginOrRefresh() {
        userAccountService.create(new CreateUserRequest("trader1", "trader1@example.com", "Trader One", "secret123", UserRole.TRADER));
        userAccountService.updateStatus("trader1", new com.sunny.trading.api.request.UpdateUserStatusRequest(false, false));

        assertThrows(DisabledException.class, () -> authService.login(new LoginRequest("trader1", "secret123")));
        assertThat(securityAuditEventRepository.findAll())
                .extracting(SecurityAuditEvent::getEventType)
                .contains("USER_STATUS_UPDATED", "AUTH_REJECTED_DISABLED");
    }

    @Test
    void logoutRevokesRefreshToken() {
        userAccountService.create(new CreateUserRequest("trader1", "trader1@example.com", "Trader One", "secret123", UserRole.TRADER));

        LoginResponse loginResponse = authService.login(new LoginRequest("trader1", "secret123"));

        authService.logout(new RefreshTokenRequest(loginResponse.refreshToken()));

        assertThat(refreshTokenRepository.findAll())
                .singleElement()
                .satisfies(token -> assertThat(token.getRevokedAt()).isNotNull());
        assertThat(securityAuditEventRepository.findAll())
                .extracting(SecurityAuditEvent::getEventType)
                .contains("LOGOUT_SUCCEEDED");
    }
}
