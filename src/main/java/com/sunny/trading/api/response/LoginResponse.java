package com.sunny.trading.api.response;

import com.sunny.trading.domain.UserRole;

import java.time.Instant;

public record LoginResponse(
        String tokenType,
        String accessToken,
        Instant expiresAt,
        String userId,
        UserRole role
) {
}
