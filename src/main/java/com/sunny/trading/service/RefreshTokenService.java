package com.sunny.trading.service;

import com.sunny.trading.domain.RefreshToken;
import com.sunny.trading.domain.UserAccount;
import com.sunny.trading.repository.RefreshTokenRepository;
import jakarta.transaction.Transactional;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Duration;
import java.time.Instant;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
public class RefreshTokenService {
    private final RefreshTokenRepository refreshTokenRepository;
    private final UserAccountService userAccountService;
    private final SecurityAuditService securityAuditService;
    private final RequestMetadataService requestMetadataService;
    private final Duration refreshTokenTtl;

    public RefreshTokenService(
            RefreshTokenRepository refreshTokenRepository,
            UserAccountService userAccountService,
            SecurityAuditService securityAuditService,
            RequestMetadataService requestMetadataService,
            @Value("${trading.security.jwt.refresh-token-ttl-days}") long refreshTokenTtlDays
    ) {
        this.refreshTokenRepository = refreshTokenRepository;
        this.userAccountService = userAccountService;
        this.securityAuditService = securityAuditService;
        this.requestMetadataService = requestMetadataService;
        this.refreshTokenTtl = Duration.ofDays(refreshTokenTtlDays);
    }

    @Transactional
    public RefreshTokenIssueResult issue(UserAccount userAccount) {
        String rawToken = UUID.randomUUID() + "." + UUID.randomUUID();
        Instant expiresAt = Instant.now().plus(refreshTokenTtl);
        RequestMetadataService.RequestMetadata requestMetadata = requestMetadataService.current();
        RefreshToken refreshToken = refreshTokenRepository.save(new RefreshToken(
                userAccount.getUserId(),
                hash(rawToken),
                expiresAt,
                requestMetadata.ipAddress(),
                requestMetadata.userAgent()
        ));
        return new RefreshTokenIssueResult(rawToken, expiresAt, refreshToken.getRefreshTokenId());
    }

    @Transactional
    public RefreshTokenIssueResult rotate(String rawRefreshToken) {
        RefreshToken refreshToken = refreshTokenRepository.findByTokenHash(hash(rawRefreshToken))
                .orElseThrow(() -> new BadCredentialsException("Invalid refresh token"));
        if (!refreshToken.isActiveAt(Instant.now())) {
            throw new BadCredentialsException("Refresh token is expired or revoked");
        }
        refreshToken.revoke();
        UserAccount userAccount = userAccountService.get(refreshToken.getUserId());
        return issue(userAccount);
    }

    @Transactional
    public void revoke(String rawRefreshToken) {
        refreshTokenRepository.findByTokenHash(hash(rawRefreshToken))
                .ifPresent(refreshToken -> {
                    if (refreshToken.getRevokedAt() == null) {
                        refreshToken.revoke();
                    }
                });
    }

    public RefreshToken getActiveToken(String rawRefreshToken) {
        RefreshToken refreshToken = refreshTokenRepository.findByTokenHash(hash(rawRefreshToken))
                .orElseThrow(() -> new BadCredentialsException("Invalid refresh token"));
        if (!refreshToken.isActiveAt(Instant.now())) {
            throw new BadCredentialsException("Refresh token is expired or revoked");
        }
        return refreshToken;
    }

    @Transactional
    public int revokeAllForUser(String userId) {
        int revokedCount = 0;
        for (RefreshToken refreshToken : refreshTokenRepository.findAllByUserId(userId)) {
            if (refreshToken.isActiveAt(Instant.now())) {
                refreshToken.revoke();
                revokedCount += 1;
            }
        }
        securityAuditService.recordForCurrentActor(
                userId,
                "REFRESH_TOKEN_REVOKE_ALL",
                Map.of(
                        "revokedCount", revokedCount
                )
        );
        return revokedCount;
    }

    public List<RefreshToken> listSessionsForUser(String userId) {
        return refreshTokenRepository.findAllByUserIdOrderByCreatedAtDesc(userId);
    }

    @Transactional
    public void revokeSessionForUser(String userId, UUID refreshTokenId) {
        RefreshToken refreshToken = refreshTokenRepository.findByRefreshTokenIdAndUserId(refreshTokenId, userId)
                .orElseThrow(() -> new IllegalArgumentException("Refresh token session not found: " + refreshTokenId));
        if (refreshToken.getRevokedAt() == null) {
            refreshToken.revoke();
        }
        securityAuditService.record(
                userId,
                userId,
                "REFRESH_TOKEN_REVOKED_SELF",
                Map.of(
                        "refreshTokenId", refreshTokenId.toString()
                )
        );
    }

    @Transactional
    public void updateSessionLabelForUser(String userId, UUID refreshTokenId, String deviceLabel) {
        RefreshToken refreshToken = refreshTokenRepository.findByRefreshTokenIdAndUserId(refreshTokenId, userId)
                .orElseThrow(() -> new IllegalArgumentException("Refresh token session not found: " + refreshTokenId));
        refreshToken.updateDeviceLabel(deviceLabel);
        securityAuditService.record(
                userId,
                userId,
                "REFRESH_TOKEN_LABEL_UPDATED",
                Map.of(
                        "refreshTokenId", refreshTokenId.toString(),
                        "deviceLabel", deviceLabel
                )
        );
    }

    @Transactional
    public int revokeOtherSessionsForUser(String userId, UUID currentRefreshTokenId) {
        int revokedCount = 0;
        for (RefreshToken refreshToken : refreshTokenRepository.findAllByUserId(userId)) {
            if (!refreshToken.getRefreshTokenId().equals(currentRefreshTokenId) && refreshToken.isActiveAt(Instant.now())) {
                refreshToken.revoke();
                revokedCount += 1;
            }
        }
        securityAuditService.record(
                userId,
                userId,
                "REFRESH_TOKEN_REVOKE_OTHERS",
                Map.of(
                        "currentRefreshTokenId", currentRefreshTokenId.toString(),
                        "revokedCount", revokedCount
                )
        );
        return revokedCount;
    }

    private String hash(String token) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            return HexFormat.of().formatHex(digest.digest(token.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException("SHA-256 not available", exception);
        }
    }

    public record RefreshTokenIssueResult(String token, Instant expiresAt, UUID refreshTokenId) {
    }
}
