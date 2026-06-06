package com.sunny.trading.api.request;

import jakarta.validation.constraints.NotNull;

public record UpdateUserStatusRequest(
        @NotNull Boolean enabled,
        @NotNull Boolean locked
) {
}
