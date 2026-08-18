package com.sunny.trading.api.response;

import com.sunny.trading.domain.RefreshToken;

import java.time.Instant;
import java.util.UUID;

public record RefreshTokenSessionResponse(
        UUID refreshTokenId,
        Instant createdAt,
        Instant expiresAt,
        Instant revokedAt,
        boolean active,
        boolean currentSession,
        String createdIpAddress,
        String createdUserAgent,
        String deviceLabel
) {
    public static RefreshTokenSessionResponse from(RefreshToken refreshToken, boolean currentSession) {
        return new RefreshTokenSessionResponse(
                refreshToken.getRefreshTokenId(),
                refreshToken.getCreatedAt(),
                refreshToken.getExpiresAt(),
                refreshToken.getRevokedAt(),
                refreshToken.isActiveAt(Instant.now()),
                currentSession,
                refreshToken.getCreatedIpAddress(),
                refreshToken.getCreatedUserAgent(),
                refreshToken.getDeviceLabel()
        );
    }
}
